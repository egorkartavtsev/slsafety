$(document).ready(function () {
    var $dtp = $('#arc-time-start');
    $dtp.datetimepicker({
            closeOnDateSelect:false,
            showSecond: true,
            format:'d.m.Y H:i:s',
            value: new Date(arcdtBegin),
            language:'ru'
    });

    $dtp = $('#arc-time-stop');
    $dtp.datetimepicker({
            closeOnDateSelect:false,
            format:'d.m.Y H:i:s',
            value: new Date(arcdtEnd),
            language:'ru'
    });
    
    //jQuery.datetimepicker.setLocale('ru');
    
    $("#arc-rewind").click(function () {
        arc_rewind();
    });

    $("#arc-play").click(arc_play);
    $("#arc-stop").click(arc_stop);
    $("#arc-step-forward").click(arc_step_forward);
    $("#arc-step-back").click(arc_step_back);

    var color = $(".header").css("background-color");
    $(".svg-fill").css("fill", color);

    $("#arc-speed").change(function () {
        ArcVideoPanel.setSpeed($(this).val());
    });

    $("#arc-time-start").change(function() {
        arc_stop();
        arc_rewind();
    });
    $("#arc-time-stop").change(function() {
        arc_stop();
        arc_rewind();
    });
    
    $("#arc-cam-select").change(function () {
        ArcVideoPanel.setCam($(this).val());
    });
    
    $("#arc-plus").on("click", arcEnlarge );
    $("#arc-minus").on("click", arcLessen );
    
    $(window).on('keyup.sl', toggleStartStop);
    
    setTimeout(function() { ArcVideoPanel.rewind("arc-cam", getStartTime()); }, 100);
});

function arcLessen() {
    var $ac = $("#arc-cam");
    var scale = $ac.data("scale") || 10;
    if(scale >= 2) {
        --scale;
        $ac.data("scale", scale);
        scale *= 10;
        $ac.css("max-width", scale + "vw")
        $ac.css("max-height", scale + "vh")
    }
}

function arcEnlarge() {
    var $ac = $("#arc-cam");
    var scale = $ac.data("scale") || 10;
    if(scale < 10) {
        ++scale;
        $ac.data("scale", scale);
        scale *= 10;
        if(scale >= 100)
            scale = 98;
        $ac.css("max-width", scale + "vw")
        $ac.css("max-height", scale + "vh")
    }
}

function arc_stop() {
    ArcVideoPanel.stop("arc-cam");
    $("#arc-play").removeClass("th_light");
    $("#arc-stop").addClass("th_light");
}

function arc_rewind() {
    ArcVideoPanel.rewind("arc-cam", getStartTime());
}

ArcVideoPanel.onStop = function() {
    $("#arc-play").removeClass("th_light");
    $("#arc-stop").addClass("th_light");
}

function getStartTime() {
    return $("#arc-time-start").datetimepicker('getValue').getTime();
}

function getStopTime() {
    return $("#arc-time-stop").datetimepicker('getValue').getTime();
}

function arc_play() {
    if($("#arc-play").hasClass("th_light"))
            return;
    ArcVideoPanel.stop("arc-cam");
    ArcVideoPanel.setSpeed($("#arc-speed").val());
    ArcVideoPanel.start("arc-cam", getStartTime(), getStopTime());

    $("#arc-play").addClass("th_light");
    $("#arc-stop").removeClass("th_light");
}

function toggleStartStop(evt) {
    evt = evt || window.event;
    if (evt.keyCode != 32)
        return;
    
    if($("#arc-play").hasClass("th_light"))
        arc_stop();
    else
        arc_play();
    
    evt.preventDefault();
    evt.stopPropagation();
    return false;
}

function arc_step_forward() {
    ArcVideoPanel.start("arc-cam", getStartTime(), 0);
}

function arc_step_back() {
    ArcVideoPanel.skip -= 2;
    if(ArcVideoPanel.skip == 0)
        ArcVideoPanel.skip = 0;
    ArcVideoPanel.start("arc-cam", getStartTime(), 0);
}

function closeArc() {
    $("#arc").hide();
    ArcVideoPanel.stop("arc-cam");
    $('#arc-time-start').datetimepicker('hide');
    $('#arc-time-stop').datetimepicker('hide');
}

// from ajax
function showArc(place) {
    if (ArcVideoPanel.timer)
        clearTimeout(ArcVideoPanel.timer);
    $("#arc-close").click(closeArc);
    $("#arcPlace").text(place);
    arc_stop();
    ArcVideoPanel.rewind("arc-cam", getStartTime());
    ArcVideoPanel.hide("arc-cam");
    $("#arc-imageTime").text("");
    $("#arc").show();
}

ArcVideoPanel.onSetImageTime = function(lst) {
    var leadingZero = function (val, count) {
        var str = val.toString();
        while(str.length < count) {
            str = '0' + str;
        }
        return str;
    }

    var t = new Date(lst);
    var str = leadingZero(t.getDate(), 2) + "." + leadingZero(t.getMonth() + 1, 2) + "." + t.getFullYear() +
            " " + leadingZero(t.getHours(), 2) + ":" + leadingZero(t.getMinutes(), 2) + ":" +
            leadingZero(t.getSeconds(), 2) + "." + leadingZero(t.getMilliseconds(), 3);
    $("#arc-imageTime").text(str);
}
