var kbnav = function () {
	var kbnav = {
		codes: {
			33: -10,	// pgup
			34: 10,		// pgdn
			35: 1000,	// end
			36: 0,		// home
			37: -1,		// left
			38: -1,		// up
			39: 1,		// right
			40: 1		// down
		//    13: 1,		// enter
		},

		$items : undefined,
		onKey : undefined,
		onFocusIn: undefined,
		onFocusOut: undefined,
		containerSel: "#alist",
		itemsSel: "tr[tabindex]",
		ctrlKey: false,

		handleKeys: function (ev) {
			var keycode = ev.keyCode;

			if(typeof kbnav.onKey == 'function') {
				if(kbnav.onKey(ev))
					return;
			}

			var off = kbnav.codes[keycode];

			if (off !== undefined) {
				var t = ev.target;
				if (t.index !== undefined) {
					var newIndex = t.index + off;
					var eat = true;
					if(off == 0)
						newIndex = 0;
					if(newIndex < 0) {
						newIndex = 0;
						eat = false;
					}
					if(newIndex >= kbnav.$items.length) {
						newIndex = kbnav.$items.length - 1;
						eat = false;
					}
					if (kbnav.$items[newIndex]) {
						kbnav.$items[newIndex].focus();
						if(eat) {
							ev.preventDefault();
							ev.returnValue = false;
							return false;
						}
					}
				}
			}
			return true;
		},

		reset: function () {
			var $table = $(kbnav.containerSel);
			kbnav.$items = $table.find("tr[tabindex]");
			for (var i = 0; i < kbnav.$items.length; i++) {
				kbnav.$items[i].index = i;
				$(kbnav.$items[i]).data('index', i);
			}
			setTimeout(function() { 
				kbnav.$items.filter(".current-kb").focus(); 
			}, 100);
		},

		init: function (params) {
			if(params != undefined) {
				kbnav.onKey = params.onKey;
				kbnav.onFocusIn = params.onFocusIn;
				kbnav.onFocusOut = params.onFocusOut;
				if(params.containerSel !== undefined)
					kbnav.containerSel = params.containerSel;
				if(params.itemsSel !== undefined)
					kbnav.itemsSel = params.itemsSel;
			}

			var $table = $(kbnav.containerSel);
			kbnav.$items = $table.find(kbnav.itemsSel);

			for (var i = 0; i < kbnav.$items.length; i++) {
				kbnav.$items[i].index = i;
				$(kbnav.$items[i]).data('index', i);
				kbnav.$items[i].onmousedown = function(ev) {
				  var idx = ev.currentTarget.index;
				  setTimeout(function() { kbnav.$items[idx].focus(); }, 100);
				};
			}

			kbnav.$items.focusin(function() { 
				if(!$(this).hasClass("focused")) {
					if(!kbnav.ctrlKey)
						kbnav.$items.filter(".current-kb").removeClass("current-kb");
					$(this).addClass("focused").addClass("current-kb").removeClass("notfocused"); 
					if(kbnav.onFocusIn !== undefined) {
						kbnav.onFocusIn(this);
					}
				}
			})
			.focusout(function() {
				if($(this).hasClass("focused")) {
					$(this).removeClass("focused").addClass("notfocused"); 
					if(kbnav.onFocusOut !== undefined) {
						kbnav.onFocusOut(this);
					}
				}
			});

			kbnav.$items.addClass("notfocused");
			$table.on('keydown', this.handleKeys);
			if(!params || !params.dontSetFocus)
				setTimeout(function(){ kbnav.$items[0].focus(); }, 100);
			
			$(window).keydown(function(event){
				kbnav.ctrlKey = event.ctrlKey;
			})
			.keyup(function(event){
				kbnav.ctrlKey = event.ctrlKey;
			});
		}
	};
	return kbnav;
}();
