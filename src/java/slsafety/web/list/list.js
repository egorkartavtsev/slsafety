var horzCount = 1;
var vertCount = 1;

var gridWidth;
var gridHeight;
var itemWidthM;
var itemHeightM;

$(document).ready(function ()
{
    calendarInit();
    var bd = $('#begin').val();
    var ed = $('#end').val();

    init_reactions_menu();

    $("#dp-begin").datetimepicker({
/*        
        showOtherMonths: true,
        gotoCurrent: false,
        showButtonPanel: true,
        altFormat: "dd.mm.yy",
        altField: "#begin",
        dateFormat: "dd.mm.yy",
*/
        closeOnDateSelect: true,
        format: "d.m.Y H:i",
        value: bd
    }); //.datepicker("option", "altField", "#begin");

    $("#dp-end").datetimepicker({
        closeOnDateSelect: true,
        format: "d.m.Y H:i",
        value: ed
//        altField: "#end",
    }); //.datetimepicker("option", "altField", "#end");

/*
    $("#tp-begin").timepicker({
        timeFormat: "HH:MM",
        altField: "#begin-time",
    }).datepicker("option", "altField", "#begin-time");
    $("#dp-begin").datepicker('setDate', bd);
//    $("#dp-end").datepicker('setDate', ed);
*/

    $(".workshops").width($(".dp-end div").width());

    $("#filter").on('submit', function () {
        var ids = [];
        $('.workshops input.site-cb:checked').each(function () {
            ids.push($(this).data("id"));
        });
        $("#sites").val(ids);
        $("#begin").val($("#dp-begin").val());
        $("#end").val($("#dp-end").val());
    });
    
    $("#nav_first").on('click', function() { nav(0); } );
    $("#nav_prev").on('click', function() { nav(1); } );
    $("#nav_next").on('click', function() { nav(3); } );
    $("#nav_last").on('click', function() { nav(4); } );
    
    //$("#ipp").val($("#nav_ipp").val());
    $("#size").val($("#nav_size").val());
    $("#nav_current").val($("#nav_cur").val());

    //updateItems();
    setTimeout(function() {
        nav(2);
    }, 500);
    
    $("#csv").on("click", function() { downloadCSV("stat") });

    initWSCB();
    
    $(".ws-cb").on("click", onClickWS);
    $(".site-cb").on("click", onClickSite);
    
//    var dat = d3.dsvFormat(";").parse($("#csv-data").text(), 
    var dat = d3.dsvFormat(";").parse($("#graph-data").text(), 
      (d) => { return { date: new Date(d["Время"]), count: +d["Всего"] }})

    calcGridSize();
    
    makeSVG("#d3svg", dat, gridWidth, itemHeightM);
    
//    updateFrames();
//    $(window).resize(updateFrames);

    $("#today-btn").on("click", onTodayClick);
    
});

function onTodayClick(e) {
    var begin = new Date(new Date().setHours(0, 0, 0, 0));
    var end = new Date(new Date().setHours(0, 0, 0, 0));
    end = new Date(end.setDate(end.getDate() + 1));
    $("#dp-begin").datetimepicker({value: begin});
    $("#dp-end").datetimepicker({value: end});
    return false;
}

function onClickWS(e) {
    var $this = $(this);
    var checked = $this.prop("checked");
    var $ws = $this.closest(".ws");
    //$ws.find(".site-cb").prop("checked", checked);
    $ws.nextUntil(".ws").find(".site-cb").prop("checked", checked);
}

function updateWSCB($ws) {
    // var $cb = $ws.find(".site-cb");
    var $cb = $ws.nextUntil(".ws").find(".site-cb");
    $ws.find(".ws-cb").prop("checked", $cb.length != 0 && $cb.length == $cb.filter(":checked").length);
}

function onClickSite(e) {
    //var $ws = $(this).closest(".ws");
    var $ws = $(this).closest(".site").prevAll(".ws:first");
    updateWSCB($ws);
}

function initWSCB() {
    $(".ws").each(function(e) { updateWSCB($(this))});
}

function updateFrame(e) {
    var $img = $(this);
    
    var $item = $img.closest(".item");
    var x = $item.data("x") || 0;
    var y = $item.data("y") || 0;
    var w = $item.data("w") || 0;
    var h = $item.data("h") || 0;

    var $frame = $item.find(".event-frame");
    var $videoHolder = $item.find(".video-holder");
    var vw = $videoHolder.width();
    var vh = $videoHolder.height();
    if(w == 0 || h == 0)
        $frame.hide();
    else {
        $frame.css("left", vw * x / 100 + "px");
        $frame.css("top", vh * y / 100 + "px");
        $frame.css("width", vw * w / 100 + "px");
        $frame.css("height", vh * h / 100 + "px");
        $frame.show();
    }
    
    x = $item.data("zx") || 0;
    y = $item.data("zy") || 0;
    w = $item.data("zw") || 0;
    h = $item.data("zh") || 0;

    $frame = $item.find(".zone-frame");
    if(w == 0 || h == 0)
        $frame.hide();
    else {
        $frame.css("left", vw * x / 100 + "px");
        $frame.css("top", vh * y / 100 + "px");
        $frame.css("width", vw * w / 100 + "px");
        $frame.css("height", vh * h / 100 + "px");
        $frame.show();
    }
}

function calcGridSize() {
    var $items = $("#items")
    gridWidth = $items.width();
    gridHeight = $("#grid-bottom-anchor").offset().top - $items.offset().top;
    var $item = $(".item:first");
    itemWidthM = $item.outerWidth(true);
    itemHeightM = $item.outerHeight(true);
    
    horzCount = Math.floor(gridWidth / itemWidthM);
    vertCount = Math.floor(gridHeight / itemHeightM) - 1;
}

function updateItems() {
    $(".item img").on("click", function() {
        $(this).next("video").show()[0].play();
        $(this).hide();
    }).on("load", updateFrame);
    $("#nav_cur").on('click', function() { nav(2); } );
    $("#graphics").show();
//    updateFrames();

    $(".mark").on("click", onClickMark);
    $(".reaction").on("click", onClickReaction);
    
    $(".btn-cam-video").on("click", onClickCamVideo);
    $(".btn-cam-arc").on("click", onClickCamArc);
    
    $(".item").each(function() {
        var $this = $(this);
        markItem($this.data("id"), $this.data("mark"));
        setReaction($this.data("id"), $this.data("reaction-id"), $this.data("reaction-name"));
    })
}

function onClickCamVideo() {
}

function onClickCamArc() {
    var $this = $(this);
    var $item = $this.closest(".item");
    var id = $item.data("id");
    window.location.href = "/arc?eid=" + id;
}


function onClickMark(e) {
    var $this = $(this);
    if($this.hasClass("mark-no-ok")) {
        if(confirm("Пометить событие, как 'Ложная тревога'?")) {
            ajaxMarkItem($this.closest(".item").data("id"), 2);
            //$this.removeClass("mark-no-ok").addClass("mark-ok");
        }
    }
    else if($this.hasClass("mark-no-att")) {
        if(confirm("Пометить событие, как 'Требует внимания'?")) {
            ajaxMarkItem($this.closest(".item").data("id"), 1);
            //$this.removeClass("mark-no-att").addClass("mark-att");
        }
    }
    else if($this.hasClass("mark-ok")) {
        if(confirm("Снять отметку 'Ложная тревога'?")) {
            ajaxMarkItem($this.closest(".item").data("id"), 0x82);
            //$this.removeClass("mark-ok").addClass("mark-no-ok");
        }
            
    }
    else if($this.hasClass("mark-att")) {
        if(confirm("Снять отметку 'Требует внимания'?")) {
            ajaxMarkItem($this.closest(".item").data("id"), 0x81);
            $this.removeClass("mark-att").addClass("mark-no-att");
        }
    }
}

function onClickReaction(e) {
    if(admin) {
        var $this = $(this);
        if($this.hasClass("reaction")) {
            $("#reactionsMenu").data("id", $this.closest(".item").data("id"));
            $("#reactionsMenu").contextmenu("open", $(this));
        }
    }
}

function nav(dir) {
    $("#nav_dir").val(dir);
    //$("#nav_ipp").val($("#ipp").val() || 0);
    $("#nav_size").val($("#size").val() || 0);
    $("#nav_cur").val($("#nav_current").val());
    $("#nav_ipp").val(horzCount * vertCount || 1);
    $("#nav_submit").click();
}

var U16To1251Map = {0: 0, 1: 1, 2: 2, 3: 3, 4: 4, 5: 5, 6: 6, 7: 7, 8: 8, 9: 9, 10: 10, 11: 11, 12: 12, 13: 13, 14: 14, 15: 15, 16: 16, 17: 17, 18: 18, 19: 19, 20: 20, 21: 21, 22: 22, 23: 23, 24: 24, 25: 25, 26: 26, 27: 27, 28: 28, 29: 29, 30: 30, 31: 31, 32: 32, 33: 33, 34: 34, 35: 35, 36: 36, 37: 37, 38: 38, 39: 39, 40: 40, 41: 41, 42: 42, 43: 43, 44: 44, 45: 45, 46: 46, 47: 47, 48: 48, 49: 49, 50: 50, 51: 51, 52: 52, 53: 53, 54: 54, 55: 55, 56: 56, 57: 57, 58: 58, 59: 59, 60: 60, 61: 61, 62: 62, 63: 63, 64: 64, 65: 65, 66: 66, 67: 67, 68: 68, 69: 69, 70: 70, 71: 71, 72: 72, 73: 73, 74: 74, 75: 75, 76: 76, 77: 77, 78: 78, 79: 79, 80: 80, 81: 81, 82: 82, 83: 83, 84: 84, 85: 85, 86: 86, 87: 87, 88: 88, 89: 89, 90: 90, 91: 91, 92: 92, 93: 93, 94: 94, 95: 95, 96: 96, 97: 97, 98: 98, 99: 99, 100: 100, 101: 101, 102: 102, 103: 103, 104: 104, 105: 105, 106: 106, 107: 107, 108: 108, 109: 109, 110: 110, 111: 111, 112: 112, 113: 113, 114: 114, 115: 115, 116: 116, 117: 117, 118: 118, 119: 119, 120: 120, 121: 121, 122: 122, 123: 123, 124: 124, 125: 125, 126: 126, 127: 127, 1027: 129, 8225: 135, 1046: 198, 8222: 132, 1047: 199, 1168: 165, 1048: 200, 1113: 154, 1049: 201, 1045: 197, 1050: 202, 1028: 170, 160: 160, 1040: 192, 1051: 203, 164: 164, 166: 166, 167: 167, 169: 169, 171: 171, 172: 172, 173: 173, 174: 174, 1053: 205, 176: 176, 177: 177, 1114: 156, 181: 181, 182: 182, 183: 183, 8221: 148, 187: 187, 1029: 189, 1056: 208, 1057: 209, 1058: 210, 8364: 136, 1112: 188, 1115: 158, 1059: 211, 1060: 212, 1030: 178, 1061: 213, 1062: 214, 1063: 215, 1116: 157, 1064: 216, 1065: 217, 1031: 175, 1066: 218, 1067: 219, 1068: 220, 1069: 221, 1070: 222, 1032: 163, 8226: 149, 1071: 223, 1072: 224, 8482: 153, 1073: 225, 8240: 137, 1118: 162, 1074: 226, 1110: 179, 8230: 133, 1075: 227, 1033: 138, 1076: 228, 1077: 229, 8211: 150, 1078: 230, 1119: 159, 1079: 231, 1042: 194, 1080: 232, 1034: 140, 1025: 168, 1081: 233, 1082: 234, 8212: 151, 1083: 235, 1169: 180, 1084: 236, 1052: 204, 1085: 237, 1035: 142, 1086: 238, 1087: 239, 1088: 240, 1089: 241, 1090: 242, 1036: 141, 1041: 193, 1091: 243, 1092: 244, 8224: 134, 1093: 245, 8470: 185, 1094: 246, 1054: 206, 1095: 247, 1096: 248, 8249: 139, 1097: 249, 1098: 250, 1044: 196, 1099: 251, 1111: 191, 1055: 207, 1100: 252, 1038: 161, 8220: 147, 1101: 253, 8250: 155, 1102: 254, 8216: 145, 1103: 255, 1043: 195, 1105: 184, 1039: 143, 1026: 128, 1106: 144, 8218: 130, 1107: 131, 8217: 146, 1108: 186, 1109: 190}

function UnicodeToWin1251(s) {
    var arr = new Uint8Array(s.length);
    for (var i = 0; i < s.length; i++) {
        var ord = s.charCodeAt(i)
        if (!(ord in U16To1251Map))
            arr[i] = 0x3f;
		else
			arr[i] = U16To1251Map[ord];
    }
    return arr;
}

function downloadCSV(name) {
    var v = $("#csv-data").text();
    if(v.length > 0) {
        var blob = new Blob([UnicodeToWin1251(v)], {type: "text/plain; charset=Windows-1251"});
        if(name === undefined)
                name = "resutls";
        saveAs(blob, name + "-" + new Date().toISOString().slice(0, -5) + ".csv");
    }
    return;
};

function clearMark(id, m) {
    var $item = $(".item[data-id=" + id + "]");
    if(m & 1)
        $item.find(".mark-att").removeClass("mark-att").addClass("mark-no-att");
    if(m & 2)
        $item.find(".mark-ok").removeClass("mark-ok").addClass("mark-no-ok");
}

function markItem(id, m) {
    var $item = $(".item[data-id=" + id + "]");
    if(m & 1)
        $item.find(".mark-no-att").removeClass("mark-no-att").addClass("mark-att");
    if(m & 2)
        $item.find(".mark-no-ok").removeClass("mark-no-ok").addClass("mark-ok");
}

function ajaxMarkItem(id, m) {
    Wicket.Ajax.get({ 
            u: getAjaxCallback() + "&m=" + m + "&id=" + id, 
            rt: 1000, 
            async: true
    });
}

function ajaxSetReaction(id, r) {
    Wicket.Ajax.get({ 
            u: getAjaxCallback() + "&r=" + r + "&id=" + id, 
            rt: 5000, 
            async: true
    });
}

function closeVideo() {
    clearTimeout(VideoPanel.timerStop);
    $("#video").hide();
    VideoPanel.stop("camera");
                    //	$("#video").find("img").hide().attr("src", "");
    var $hls = $("#hls");
    $hls[0].pause();
    hls.stopLoad();
    hls.destroy();
    $hls.hide();
}

function showVideo(place) {
    VideoPanel.timerStop = setTimeout(closeVideo, 1000 * 60);
    $("#close").click(closeVideo);
    VideoPanel.start("camera", 40);
    $("#videoPlace").text(place);
    $("#hls").hide();
    $("#camera").show();
    $("#video").show();
    $("#wait").hide();
    setTimeout(function(){
            $("#video").find("img").hide().attr("src", "");
    }, 200);
}

function init_reactions_menu() {
    $("#reactionsMenu").contextmenu({
        preventSelect: true,
        autoTrigger: true,
        taphold: true,
        show: { effect: "none" },
        hide: { effect: "none" },
        menu: reactions,
        select: function (event, ui) {
            ajaxSetReaction($("#reactionsMenu").data("id"), ui.cmd);
        }
    });
}

function setReaction(event_id, reaction_id, reaction_name) {
    var $item = $(".item[data-id="+event_id+"]");
    $item.data("reaction-id", reaction_id);
    var $reaction = $item.find(".reaction");
    if(reaction_id == 0) {
        $reaction.removeClass("on").addClass("off");
        $reaction.attr("title", "Нет реакции");
    } else {
        $reaction.removeClass("off").addClass("on");
        $reaction.attr("title", reaction_name)
    }
}
