function header_init() {
    init_menu();

  $("#menu").on('click', function() {
    $(document).contextmenu("open", $(this));
  });
}

function init_menu() {
    $(document).contextmenu({
        delegate: '#menu',
        preventSelect: true,
        autoTrigger: true,
        taphold: true,
        show: { effect: "none" },
        hide: { effect: "none" },
        menu: [
            { title: "События", cmd: "menuList" },
            { title: "Расположение", cmd: "menuLocations" },
            { title: "Камеры", cmd: "menuCams" },
            { title: "Пользователи", cmd: "menuUsers" },
            { title: "Реакции", cmd: "menuReactions" },
            { title: "Настройки", cmd: "menuSettings" },
            { title: "Выход", cmd: "menuExit" },
        ],
        select: function (event, ui) {
            switch (ui.cmd) {
                case "menuList":
                    window.location.href = "/list";
                    break;
                case "menuUsers":
                    window.location.href = "/users";
                    break;
                case "menuLocations":
                    window.location.href = "/locations";
                    break;
                case "menuCams":
                    window.location.href = "/cams";
                    break;
                case "menuSettings":
                    window.location.href = "/settings";
                    break;
                case "menuReactions":
                    window.location.href = "/reactions";
                    break;
                case "menuExit":
                    window.location.href = "/logout";
                    break;
            }
        },
        beforeOpen: function (event, ui) {
            var admin = $("#menu").data("admin") == 1;
            $(document).contextmenu("showEntry", "menuUsers", admin);
            $(document).contextmenu("showEntry", "menuLocations", admin);
            $(document).contextmenu("showEntry", "menuCams", admin);
            $(document).contextmenu("showEntry", "menuSettings", admin);
        }
    });
}
