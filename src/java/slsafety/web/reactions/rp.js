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

function editReaction(addReaction) {
    var id = 0;
    var name = "";
    var comment = "";
    if (!addReaction) {
        var $tr = $("#alist .current-kb").first();
        var $name = $tr.find(".name")
        var $comment = $tr.find(".comment")
        id = $name.data("id");
        name = $name.text();
        comment = $comment.text();
    }
    
    $("#reactionDlg").dialog({
        title: "Реакция",
        width: "auto",
        resizable: false,
        modal: true,
        open: function () {
            $("#dlgId").val(id);
            $("#dlgName").val(name);
            $("#dlgComment").val(comment);
        },
        buttons: [
            {
                text: "OK",
                click: function () {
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
                editReaction();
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

    $("#addReaction").click(function () {
        editReaction(true);
        return false;
    });

    $("#editReaction").click(function () {
        editReaction(false);
        return false;
    });

    $("#delReaction").click(function (ev) {
        canceled = false;
        var $tr = $("#alist .current-kb").closest("tr").first();
        var name = $tr.find("td .name").text();
        if (!confirmDelete(name)) {
            canceled = true;
            ev.preventDefault();
            ev.stopPropagation();
            return false;
        }
    });

    $(".reaction").dblclick(function () {
        editReaction();
    });
}

var canceled = false;
function getCurId() {
    if (canceled)
        return 0;
    var $item = $("#alist .current-kb").closest("tr").first().find("td .name");
    return $item.data("id");
}

function confirmDelete(тame) {
    return confirm("Удалить реакцию '" + тame + "'");
}
