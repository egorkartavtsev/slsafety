function ajaxDelItem(t, id) {
    Wicket.Ajax.get({ 
            u: getAjaxCallback() + "&c=d&t=" + t + "&id=" + id, 
            rt: 1000, 
            async: true
    });
}

function loc_init() {
    kbnav.init({
            containerSel: ".alist",
            onKey: function (ev) {
            },
            onFocusIn: function (el) {
            }
    });

    $("#btn_del").on('click', delItem);
    
    $("#btn_edit").on('click', onEdit);
    
    $("#btn_add_ws").click(function () {
        editLoc("w", true);
        return false;
    });
    
    $("#btn_add_site").click(function () {
        editLoc("s", true);
        return false;
    });
    
    $("#btn_add_cam").click(function () {
        addCamDlg();
        return false;
    });
}

function addCamDlg() {
    var $cur = $(".current-kb").first();
    if(!$cur.hasClass("site"))
        return;
    
    var id = $cur.data("id");
    
    $("#camDlg").dialog({
        title: "Камеры",
        width: "auto",
        resizable: false,
        modal: true,
        open: function () {
            $("#dlgSiteId").val(id);
        },
        buttons: [
            {
                text: "OK",
                click: function () {
                    $("#camSubmit").click();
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
    .on('keyup keypress', function(e) {
        var keyCode = e.keyCode || e.which;
        if (keyCode === 13) { 
            e.preventDefault();
            return false;
        }
    });
}

function editLoc(type, addNew) {
    var id = 0;
    var name = "";
    var parentId = 0;
    
    var $cur = $(".current-kb").first();
    
    parentId = $cur.data("id");
    
    if(addNew) {
        if(type == "s") {
            if(!$cur.hasClass("workshop"))
                return;
        }
    } else {
        name = $cur.find("td").text();
        id = $cur.data("id");
        if(type == "s")
            parentId = $cur.prevAll('.workshop').first().data("id");
    }
    
    var title = (type == "s" ? "Площадка" : "Цех");

    $("#addDlg").dialog({
        title: title,
        width: "auto",
        resizable: false,
        modal: true,
        open: function () {
            $("#dlgId").val(id);
            $("#dlgParentId").val(parentId);
            $("#dlgType").val(type);
            $("#dlgName").val(name);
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
    .on('keyup keypress', function(e) {
        var keyCode = e.keyCode || e.which;
        if (keyCode === 13) { 
            e.preventDefault();
            return false;
        }
    });
    
    return false;
}

function onEdit(e) {
    var $cur = $(".current-kb");
    
    if($cur.hasClass("workshop")) {
        editLoc("w", false);
    } else if($cur.hasClass("site")) {
        editLoc("s", false);
    }
}


function delItem(e) {
    var $cur = $(".current-kb");
    var yes = confirm("Удалить элемент '" + $cur.find("td").text() + "'?");
    if(!yes)
        return;
    var t = "";
    if($cur.hasClass("cam"))
        t = "c";
    else if($cur.hasClass("site"))
        t = "s";
    else if($cur.hasClass("workshop"))
        t = "w";
    var id = $cur.data("id");
    ajaxDelItem(t, id);
}
