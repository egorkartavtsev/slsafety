ArcVideoPanel = {
    skip: 0,
    speed: 25,
    stopOnLoad: 0,
    cam: 0,

    rewind: function (id, startTime) {
        ArcVideoPanel.skip = 0;
        ArcVideoPanel.imageTime = 0;
        ArcVideoPanel.start(id, startTime, 0);
    },

    setSpeed: function (speed) {
        ArcVideoPanel.speed = speed | 1;
    },

    setCam: function (cam) {
        ArcVideoPanel.cam = cam;
    },

    start: function (id, startTime, stopTime) {
        // Controls
        var $video = $("#" + id);
        var $samples = $video.find("img");

        // Get url
        var url = $video.get(0).load_url;
        if (!url) {
            $samples.each(function () {
                var src = $(this).attr("src");
                if (src.length > 0) {
                    url = src;
                    return false;
                }
            });
            url += url.indexOf("?") !== -1 ? "&" : "?";
            $video.get(0).load_url = url;
        }

        // Video loader
        $samples.off('load error');
        $video.stopTime();

        var loadStartTime = 0;
        
        function load(toSkip) {
            toSkip = toSkip | 1;
            loadStartTime = new Date().getTime();
            var $videoCont = $video.parent();
            var width = $video.width();
            var height = $video.height();
            var newUrl = url + "width=" + width
                    + "&height=" + height
                    + "&arc_cam=" + ArcVideoPanel.cam
                    + "&arc_rt=" + startTime
                    + "&arc_skip=" + ArcVideoPanel.skip
                    + "&arc_t=" + loadStartTime;
            ArcVideoPanel.skip += toSkip;
            $($samples[current]).attr("src", newUrl);
        }
        
        function getImageTime() {
            Wicket.Ajax.get({
                u: ArcVideoPanel.avpCB,
                rt: 10000,
                async: true,
                sh:
                    [
                        function () {
                            return;
                        }
                    ]
            });
        }
        
        var current = 0, last = -1;
        $samples.on('load error', function (event) {
            if (event.type === 'load') {
                $($samples[current]).show();
                if (last >= 0) {
                    $($samples[last]).hide();
                }
                last = current;
                current++;
                if (current >= $samples.length)
                    current = 0;
                getImageTime();
            } else if (event.type === 'error') {
            }
            
            if(!stopTime || ArcVideoPanel.imageTime >= stopTime) {
                ArcVideoPanel.stop(id);
                if(ArcVideoPanel.onStop)
                    ArcVideoPanel.onStop();
                return;
            }

            if(ArcVideoPanel.speed < 25) {
                if(ArcVideoPanel.speed < 1)
                    ArcVideoPanel.speed = 1;
                var delay = loadStartTime + 1000 / ArcVideoPanel.speed - new Date().getTime();
                console.log("delay: " + delay);
                if (delay > 1) {
                    $video.oneTime(delay, function () {
                            load();
                    });
                } else {
                    load();
                }
            } else {
                $video.oneTime(40, function () {
                    load(ArcVideoPanel.speed / 25);
                });
            }
        });

        // Start
        load();
    }
    , stop: function (id) {
        // Controls
        var $video = $("#" + id);
        var $samples = $video.find("img");

        // Stop
        $samples.off('load error');
        $video.stopTime();
    }
    , hide: function (id) {
        var $video = $("#" + id);
        var $samples = $video.find("img").hide();
    }
    
    , setImageTime: function(lst) {
        ArcVideoPanel.imageTime = lst;
        if(ArcVideoPanel.onSetImageTime)
            ArcVideoPanel.onSetImageTime(lst);
    }
};
