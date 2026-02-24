function nsdGetSearchParams() {
	var params = "";
	params += $("#nsdAddress").val() + "," +
		$("#nsdUser").val() + "," +
		$("#nsdPass").val();
	return params;
}

function nsdSetHandler() {
	var $cams = $("#nsdCamList .nsdCam");
	$cams.off("mousedown");
	$cams.on("mousedown", function() {
		$cams.removeClass("focused current-kb");
		var $this = $(this);
		$this.addClass("focused current-kb");
		$("#nsdAddress").val($this.data("address"));
		$("#nsdUser").val($this.data("user"));
		$("#nsdPass").val($this.data("pass"));
	});
}

function nsdOnNewList() {
	nsdSetHandler();
}

function netSearchDlg(params) {
	params = params || {};
	$("#netSearchDlg").dialog({
		title: "Выбор камеры",
		width: "auto",
		resizable: false,
		modal: true,
		open: function () {
			$("#nsdAddress").val(params.address || "");
			$("#nsdUser").val(params.user || "");
			$("#nsdPass").val(params.pass || "");
			nsdSetHandler();
			$("#nsdCamList .nsdCam").removeClass("focused current-kb");
			if(params.mkHash) {
				$(".nsdCam[data-mkhash='" + params.mkHash + "']").addClass("focused .current-kb");
			}
		},
		buttons: [
			{
				text: "OK",
				click: function () {
					var $sel = $("#nsdCamList .current-kb");
					if($sel.length == 0) {
						alert("Необходимо выбрать камеру");
						return;
					}
					$(this).dialog("close");
					if(params && params.onOK) {
						params.onOK({
							address: $sel.data("address"),
							user: $sel.data("user"),
							pass: $sel.data("pass"),
							name: $sel.data("name"),
							mkHash: $sel.data("mkhash")
						});
					}
				}
			},
			{
				text: "Отмена",
				click: function () {
					$(this).dialog("close");
				}
			}
		]
	});
}
