function calcLayout() {
    $(".top-grid").height($(window).height() + "px");
    $(".top-content").height(
            $(".top-grid").height() - $(".top-header").height() * 2 + "px"
            );
    var trph = $(".top-right-panel").height();
    var brph = $(".bottom-right-panel").height();
    $(".right-panel").height($(".top-content").height() - brph - trph - 2 + "px");
    $(".left-panel").height($(".top-content").height() - brph - trph - 2 + "px");
}

function editUser(addUser) {
    var id = 0;
    var role = 0;
    var name = "";
    var email = "";
    var sites = [];
    if (!addUser) {
        var $tr = $("#alist .current-kb").first();
        var $name = $tr.find(".name")
        id = $name.data("id");
        email = $name.data("email");
        name = $name.text();
        role = $name.data("role");
        sites = $name.data("sites");
    }
    $("#userDlg").dialog({
        title: "Пользователь",
        width: "auto",
        resizable: false,
        modal: true,
        open: function () {
            $("#dlgId").val(id);
            $("#dlgName").val(name);
            $("#dlgEmail").val(email);
            $("#dlgPass").val("");
            $("input[name=dlgRole][data-val=" + role + "]").prop("checked", true);
            $('.workshops input').each(function() {
                var $this = $(this);
                $this.prop("checked", sites.includes($this.data("id")));
            });                    
        },
        buttons: [
            {
                text: "OK",
                click: function () {
                    var ids = [];
                    $('.workshops input:checked').each(function() {
                        ids.push($(this).data("id"));
                    });                    
                    $("#dlgSites").val(ids);
                    $("#submit").click();
                }
            },
            {
                text: "Отмена",
                click: function () {
                    $(this).dialog("close");
                }
            }
        ]
    })
    .keydown(function (event) {
        if (event.keyCode == 13) {
        }
    });
    return false;
}

function init() {
    var focusTimer = 0;
    kbnav.init({
        containerSel: ".alist",
        onKey: function (ev) {
            if (ev.keyCode == 13) { // enter
                editUser();
                return false;
            } else if (ev.keyCode == 46) { // del
                var t = ev.target;
                var a = $(t).find("a.del");
                a[0].click();
                return true;
            }
        },
        onFocusIn: function (el) {
            clearTimeout(focusTimer);
            focusTimer = setTimeout(function () {
                el.click();
            }, 500);
        }
    });

    Array.prototype.contains = function (obj) {
        var i = this.length;
        while (i--) {
            if (this[i] == obj) {
                return true;
            }
        }
        return false;
    }

    $("#addUser").click(function () {
        editUser(true);
        return false;
    });

    $("#editUser").click(function () {
        editUser(false);
        return false;
    });

    $("#delUser").click(function () {
        canceled = false;
        var $tr = $("#alist .current-kb").closest("tr").first();
        var userName = $tr.find("td.name").text();
        if (!confirmDelete(userName)) {
            canceled = true;
            ev.preventDefault();
            ev.stopPropagation();
            return false;
        }
    });

    $(".user").dblclick(function () {
        editUser();
    });
}

var canceled = false;
function getCurId() {
    if (canceled)
        return 0;
    var $item = $("#alist .current-kb").closest("tr").first().find("td.name");
    return $item.data("id");
}

function confirmDelete(userName) {
    return confirm("Подтвердите удаление пользователя '" + userName + "'");
}
