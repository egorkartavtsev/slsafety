function editCam() {
    var id = 0;
    var name = "";
    var host = "";
    var user = "";
    var pass = "";
    var standby = 0;
    
    var $tr = $("#alist .current-kb").first();
    var $name = $tr.find(".name")
    name = $name.text();
    id = $tr.data("id");
    host = $tr.data("host");
    user = $tr.data("user");
    pass = $tr.data("pass");
    standby = $tr.data("standby");
    va_id = $tr.data("va_id");
    
    $("#camDlg").dialog({
        title: "Камера",
        width: "auto",
        resizable: false,
        modal: true,
        open: function () {
            $("#dlgId").val(id);
            $("#dlgName").val(name);
            $("#dlgHost").val(host);
            $("#dlgUser").val(user);
            $("#dlgPass").val(pass);
            $("#dlgStandby").prop('checked', standby);
            $("#dlg-va-id").val(va_id);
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

    $("#editCam").click(function () {
        editCam(false);
        return false;
    });

    $(".cam").dblclick(function () {
        editCam();
    });
}

function getCurId() {
    var $item = $("#alist .current-kb").closest("tr").first();
    return $item.data("id");
}

$(document).ready(init);
