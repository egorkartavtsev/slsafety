package slsafety.web.list;
import gc.Camera;
import gc.Server;
import gc.User;
import gc.video.ISampleSource;
import gc.wicket.video.VideoPanel;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.commons.lang3.time.FastDateFormat;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.WicketRuntimeException;
import org.apache.wicket.ajax.AbstractDefaultAjaxBehavior;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxFallbackLink;
import org.apache.wicket.ajax.markup.html.form.AjaxSubmitLink;
import org.apache.wicket.authroles.authorization.strategies.role.Roles;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.behavior.AttributeAppender;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.CheckBox;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.HiddenField;
import org.apache.wicket.markup.html.image.Image;
import org.apache.wicket.markup.html.list.AbstractItem;
import org.apache.wicket.markup.html.media.video.Video;
import org.apache.wicket.markup.repeater.RepeatingView;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.IRequestParameters;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.request.resource.AbstractResource.ResourceResponse;
import org.apache.wicket.request.resource.IResource;
import org.apache.wicket.request.resource.IResource.Attributes;
import org.apache.wicket.request.resource.ResourceReference;
import org.apache.wicket.resource.FileSystemResource;
import org.apache.wicket.resource.FileSystemResourceReference;
import org.apache.wicket.util.string.StringValue;
import org.apache.wicket.util.template.PackageTextTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.api.EventData;
import slsafety.app.AuthUser;
import slsafety.app.DailyStatData;
import slsafety.app.LocStat;
import slsafety.app.Session;
import slsafety.app.StatData;
import slsafety.app.TheApp;
import slsafety.app.config.Cam;
import slsafety.app.config.Location;
import slsafety.app.config.Reaction;
import slsafety.app.config.Site;
import slsafety.app.config.Workshop;
import slsafety.web.BasePage;
@AuthorizeInstantiation(Roles.USER)
public class ListPage extends BasePage {
    public static final Logger logger = LoggerFactory.getLogger(ListPage.class);
    static FastDateFormat dtFormat = FastDateFormat.getInstance("dd.MM.yyyy HH:mm");
    public static FastDateFormat dirDateFormat = FastDateFormat.getInstance("yyyy/MM/dd/");
    VideoPanel videoPanel;
    HiddenField<String> beginField;
    HiddenField<String> endField;
    HiddenField<String> sitesField;
    HiddenField<Integer> navDirField;
    HiddenField<Integer> navIPPField;
    HiddenField<Integer> navSizeField;
    Label navCurField;
    Label navTotalField;
    CheckBox markAttField;
    CheckBox markOkField;
    CheckBox markReactionField;
    CheckBox markNoMarksField;
    int totalCount = 0;
    Integer curPage = 1;
    Integer totalPages = 0;
    Model<Integer> curPageModel = Model.of(curPage);
    Model<Integer> totalPagesModel = Model.of(totalPages);
    Integer ipp = 12;
    Integer size = 1;
    String beginStr;
    String endStr;
    ArrayList<Integer> sites = new ArrayList<>();
    boolean markAtt = false;
    boolean markOk = false;
    boolean markReaction = false;
    boolean markNoMarks = false;
    AbstractItem items;
    RepeatingView view;
    public static final long hourMS = 3600L * 1 * 1000;
    public static final long dayMS = 3600L * 24 * 1000;
    long time_end = LocalDate.now().atStartOfDay().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() + dayMS;
    long time_begin = time_end - dayMS * 31;
    public static class FSResRef extends FileSystemResourceReference {
        String path;
        public FSResRef(String name, String path) {
            super(name);
            this.path = path;
        }
        @Override
        public IResource getResource() {
            return new FileSystemResource() {
                private static final long serialVersionUID = 1L;
                protected ResourceResponse newResourceResponse(Attributes attributes) {
                    try {
                        ResourceResponse rr = createResourceResponse(Paths.get(path));
                        rr.disableCaching();
                        return rr;
                    } catch(WicketRuntimeException ex) {
                        ResourceResponse rr = new ResourceResponse();
                        rr.setError(404);
                        return rr;
                    }
                }
            };
        }
    }
    public ArrayList<Integer> getCams() {
        Session session = Session.get(this);
        boolean isAdmin = session.getRoles().hasRole(Roles.ADMIN);
        ArrayList<Integer> allowedSites = Session.get(this).getSites();
        ArrayList<Integer> cams = new ArrayList<>();
        for(Cam cam : TheApp.getTheApp().getAllCams()) {
            if((isAdmin || allowedSites.contains(cam.site_id))
                    && (sites.isEmpty() || sites.contains(cam.site_id))) {
                cams.add(cam.cam_id);
            }
        }
        return cams;
    }
    public void addHiddenEvent() {
        items.removeAll();
        items.add(view = new RepeatingView("item"));
        AbstractItem item = new AbstractItem(view.newChildId());
        item.add(new AttributeAppender("style", "; visibility: hidden;"));
        view.add(item);
        item.add(new Label("item-label-date", ""));
        AbstractItem loc = new AbstractItem("item-label-location");
        item.add(loc);
        loc.add(new Label("item-label-ws", ""));
        loc.add(new Label("item-label-site", ""));
        item.add(new Label("item-label-cam", ""));
        item.add(new AbstractItem("item-image"));
        item.add(new AbstractItem("item-video"));
        item.add(new AbstractItem("arc"));
        item.add(new AbstractItem("live"));
    }
    public void fillEvents(List<EventData> events) {
        int n = 0;
        long time = System.currentTimeMillis();
        TheApp theApp = TheApp.getTheApp();
        FastDateFormat fdf = FastDateFormat.getInstance("yyyy-MM-dd HH:mm:ss");
        items.removeAll();
        items.add(view = new RepeatingView("item"));
        ArrayList<Integer> cams = getCams();
        AuthUser user = Session.get(this).getUser();
        Roles roles = user.getRoles();
        boolean hasArc = roles.hasRole(Roles.ADMIN) || roles.hasRole(AuthUser.ROLE_WS_ADMIN);
        for(int i = 0; i < events.size(); ++i) {
            EventData event = events.get(i);
            if(event.time < time_begin || event.time > (time_end))
                continue;
            if(!cams.contains(event.cam_id))
                continue;
            ++n;
            AbstractItem item = new AbstractItem(view.newChildId());
            view.add(item);
            String labelDate = fdf.format(event.time);
            String labelWs = "";
            String labelSite = "";
            String labelCam = "";
            Location loc = theApp.getLocationByCamId(event.cam_id);
            if(loc != null) {
                labelWs = loc.ws.name;
                labelSite = " - " + loc.site.name;
            } else {
                labelCam = String.format("[Камера#%d]", event.cam_id);
            }
            String labelVideo = labelSite;
            item.add(new Label("item-label-date", labelDate));
            AbstractItem ll = new AbstractItem("item-label-location");
            item.add(ll);
            ll.add(new AttributeModifier("title", String.format("%s - %s", labelWs, labelSite)));
            ll.add(new Label("item-label-ws", labelWs));
            ll.add(new Label("item-label-site", labelSite));
            item.add(new Label("item-label-cam", labelCam));
            AbstractItem arc = new AbstractItem("arc");
            arc.setVisible(hasArc);
            item.add(arc);
            String dirName = theApp.getDataPath() + dirDateFormat.format(event.time);
            String pathName = String.format("%s/%s.jpg", dirName, event.guid);
            ResourceReference resImage = new FSResRef("imageRef-" + n + "-" + time, pathName);
            IResource ir = resImage.getResource();
            item.add(new Image("item-image", ir));
            pathName = String.format("%s/%s.mp4", dirName, event.guid);
            ResourceReference resVideo = new FSResRef("videoRef-" + n + "-" + time, pathName);
            Video video = new Video("item-video", resVideo);
            video.setAutoplay(false);
            video.setControls(true);
            video.setLooping(false);
            video.setType("video/mp4");
            video.setPoster(resImage);
            item.add(video);
            item.add(AttributeModifier.append("data-id", event.event_id));
            item.add(AttributeModifier.append("data-mark", event.mark));
            item.add(AttributeModifier.append("data-reaction-id", event.reaction_id));
            item.add(AttributeModifier.append("data-reaction-name", event.reaction_name));
            int x, y, w, h;
            if(event.rcObj != null) {
                x = event.rcObj.x;
                y = event.rcObj.y;
                w = event.rcObj.width;
                h = event.rcObj.height;
                if(x + w > 100)
                    w = 100 - x;
                if(y + h > 100)
                    h = 100 - y;
                item.add(AttributeModifier.append("data-x", x));
                item.add(AttributeModifier.append("data-y", y));
                item.add(AttributeModifier.append("data-w", w));
                item.add(AttributeModifier.append("data-h", h));
            }
            if(event.rcZone != null) {
                x = event.rcZone.x;
                y = event.rcZone.y;
                w = event.rcZone.width;
                h = event.rcZone.height;
                if(x + w > 100)
                    w = 100 - x;
                if(y + h > 100)
                    h = 100 - y;
                item.add(AttributeModifier.append("data-zx", x));
                item.add(AttributeModifier.append("data-zy", y));
                item.add(AttributeModifier.append("data-zw", w));
                item.add(AttributeModifier.append("data-zh", h));
            }
            item.add(new AjaxFallbackLink("live") {
                @Override
                public void onClick(AjaxRequestTarget art) {
                    String server = loc.cam.host;
                    int port = 3107;
                    String parts[] = server.split(":");
                    if (parts.length == 2) {
                        server = parts[0];
                        try {
                            port = Integer.parseInt(parts[1]);
                        } catch (Exception ex) {
                        }
                    }
                    videoPanel.setCamera(new Camera(new Server(server, port), loc.cam.mk_hash));
                    videoPanel.setUser(new User(loc.cam.user, loc.cam.pass));
                    videoPanel.setOutputMarkupPlaceholderTag(true);
                    art.appendJavaScript("showVideo('" + labelVideo + "');");
		}
            });
        }
    }
    public ListPage(PageParameters params) {
        super(params);
        TheApp theApp = TheApp.getTheApp();
        getParams(params);
        items = new AbstractItem("items");
        add(items);
        items.setOutputMarkupId(true);
        view = new RepeatingView("item");
        items.add(view);
        addHiddenEvent();
        add(navCurField = new Label("nav_cur", curPageModel));
        add(navTotalField = new Label("nav_total", totalPagesModel));
        navCurField.setOutputMarkupId(true);
        navTotalField.setOutputMarkupId(true);
        Form navForm = new Form("nav_form");
        add(navForm);
        navForm.add(navDirField = new HiddenField("nav_dir", Model.of(0)));
        navForm.add(navIPPField = new HiddenField("nav_ipp", Model.of(ipp)));
        navForm.add(navSizeField = new HiddenField("nav_size", Model.of(size)));
        navForm.add(new AjaxSubmitLink("nav_submit") {
            @Override
            protected void onSubmit(AjaxRequestTarget art, Form form) {
                int dir = navDirField.getModelObject();
                ipp = navIPPField.getModelObject();
                size = navSizeField.getModelObject();
                if(ipp < 1)
                    ipp = 1;
                if(ipp > 50)
                    ipp = 50;
                totalPages = (totalCount + ipp - 1)/  ipp;
                if(dir == 0)
                    curPage = 1;
                else if(dir == 1) {
                    --curPage;
                    if(curPage < 1)
                        curPage = 1;
                }
                else if(dir == 3)
                    curPage = Math.max(1, Math.min(curPage + 1, totalPages));
                else if(dir == 4)
                    curPage = Math.max(1, totalPages);
                curPageModel.setObject(curPage);
                totalPagesModel.setObject(totalPages);
                art.add(navCurField);
                art.add(navTotalField);
                art.add(items);
                TheApp theApp = TheApp.getTheApp();
                ArrayList<Cam> cams = theApp.getAllowedCams(Session.get(this).getUser(), sites);
                ArrayList<EventData> events = theApp.getEvents(
                        time_begin, time_end, cams, markAtt, markOk,  markReaction, markNoMarks, ipp, curPage);
                fillEvents(events);
                art.appendJavaScript("; updateItems();");
            }
        });
        Form form = new Form("form") {
            @Override
            protected void onSubmit() {
                String sBegin = beginField.getModelObject();
                String sEnd = endField.getModelObject();
                ArrayList<Integer> sites = new ArrayList<Integer>();
                try {
                    String[] sitesStr = sitesField.getModelObject().split(",");
                    for (String number : sitesStr) {
                        sites.add(Integer.parseInt(number.trim()));
                    }
                } catch(Exception ex) {
                }
                markAtt = markAttField.getModelObject();
                markOk = markOkField.getModelObject();
                markReaction = markReactionField.getModelObject();
                markNoMarks = markNoMarksField.getModelObject();
                PageParameters p = new PageParameters();
                p.add("bd", sBegin);
                p.add("ed", sEnd);
                if(!sites.isEmpty())
                    p.add("s", sitesField.getModelObject());
                p.add("at", markAtt);
                p.add("ok", markOk);
                p.add("re", markReaction);
                p.add("nm", markNoMarks);
                setResponsePage(ListPage.class, p);
            }
        };
        add(form);
        form.add(beginField = new HiddenField("begin", Model.of(beginStr)));
        form.add(endField = new HiddenField("end", Model.of(endStr)));
        form.add(sitesField = new HiddenField("sites", Model.of("")));
        form.add(markAttField = new CheckBox("mark-att", Model.of(markAtt)));
        form.add(markOkField = new CheckBox("mark-ok", Model.of(markOk)));
        form.add(markReactionField = new CheckBox("mark-reaction", Model.of(markReaction)));
        form.add(markNoMarksField = new CheckBox("mark-no-marks", Model.of(markNoMarks)));
        view = new RepeatingView("loc-item");
        form.add(view);
        addReactions();
        ArrayList<Cam> cams = theApp.getAllowedCams(Session.get(this).getUser(), sites);
        StatData stat = theApp.getEventsStat(time_begin, time_end, cams, markAtt, markOk, markReaction, markNoMarks);
        totalCount = stat.total;
        addCount(form, "total-attentions", stat.total_attentions);
        addCount(form, "total-false-alarms", stat.total_false_alarms);
        addCount(form, "total-reactions", stat.total_reactions);
        addCount(form, "total-no-marks", stat.total_no_marks);
        fillLocations(form, view, Session.get(this).getUser(), stat);
        DailyStatData dailyStat = getDailyStat(cams);
        fillCSV(dailyStat);
        AbstractItem csvButton = new AbstractItem("csv-button");
        Roles roles = Session.get(this).getUser().getRoles();
        csvButton.setVisible(roles.hasRole(Roles.ADMIN) || roles.hasRole(AuthUser.ROLE_WS_ADMIN));
        add(csvButton);
        add(new AbstractDefaultAjaxBehavior() {
            @Override
            protected void respond(AjaxRequestTarget target) {
                IRequestParameters params = RequestCycle.get().getRequest().getRequestParameters();
                StringValue idVal = params.getParameterValue("id");
                StringValue mVal = params.getParameterValue("m");
                StringValue rVal = params.getParameterValue("r");
                long id = idVal.toLong();
                if(!mVal.isEmpty()) {
                int m = mVal.toInt();
                if((m & 0x80) != 0) {
                    if(TheApp.getTheApp().clearMark(id, m & 0x7f)) {
                        target.appendJavaScript(String.format("; clearMark(%d, %d);", id, m & 0x7f));
                    }
                } else {
                    if(TheApp.getTheApp().addMark(id, m)) {
                        target.appendJavaScript(String.format("; markItem(%d, %d);", id, m));
                    }
                }
                } else if (!rVal.isEmpty()) {
                    AuthUser user = Session.get(ListPage.this).getUser();
                    Roles roles = user.getRoles();
                    if(roles.hasRole(Roles.ADMIN) || roles.hasRole(AuthUser.ROLE_WS_ADMIN)) {
                        int r = rVal.toInt();
                        String name = TheApp.getTheApp().setReaction(id, r);
                        if(name != null) {
                            target.appendJavaScript(String.format("; setReaction(%d, %d, '%s');", id, r, StringEscapeUtils.escapeJson(name)));
            }
                    }
                }
            }
            @Override
            public void renderHead(Component component, IHeaderResponse response) {
                super.renderHead(component, response);
                Map<String, Object> map = new HashMap<>();
                map.put("callbackUrl", getCallbackUrl().toString());
                String js = new PackageTextTemplate(this.getClass(), "ajax_list.js").asString(map);
                response.render(JavaScriptHeaderItem.forScript(js, "ajax_list"));
            }
        });
        videoPanel = new VideoPanel("camera", new Camera(new Server("127.0.0.1"), ""), new User("", ""), 40, false, false) {
            @Override
            public ISampleSource getSampleSource() {
                return TheApp.getTheApp().getVideoManager();
            }
        };
        add(videoPanel);
    }
    void addCount(WebMarkupContainer item, String label, int count) {
        item.add(new Label(label, count == 0 ? "" : String.format("%d", count)));
    }
    void addCount(WebMarkupContainer item, String label, Object object, String fieldName) {
        try {
            String value = "";
            if(object != null) {
                Field field = object.getClass().getDeclaredField(fieldName);
                field.setAccessible(true);
                Integer count = (Integer)field.get(object);
                if(count != 0)
                    value = String.format("%d", count);
            }
            item.add(new Label(label, value));
        } catch (NoSuchFieldException | SecurityException | IllegalArgumentException | IllegalAccessException ex) {
        }
    }
    void addReactions() {
        ArrayList<Reaction> reactions = TheApp.getTheApp().getReactions();
        StringBuilder sb = new StringBuilder();
        Roles roles = Session.get(this).getUser().getRoles();
        sb.append(String.format("var admin = %d;\n", roles.hasRole(Roles.ADMIN) || roles.hasRole(AuthUser.ROLE_WS_ADMIN) ? 1 : 0));
        sb.append("var reactions = [\n");
        sb.append("{ title: '<Нет реакции>', cmd: '0' },\n");
        for(Reaction r : reactions) {
            sb.append(String.format("{ title: '%s', cmd: '%s' },\n",
                    StringEscapeUtils.escapeJson(r.name), r.id));
        }
        sb.append("];\n");
        add(new Label("reactions", sb.toString()).setEscapeModelStrings(false));
    }
    void fillCSV(DailyStatData dailyStat) {
        StringBuilder csv = new StringBuilder();
        StringBuilder graph = new StringBuilder();
        csv.append("Время");
        graph.append("Время");
        for(LocStat ls : dailyStat.locCounts) {
            Location loc = ls.loc;
            String siteName = ls.loc.site.name;
            String wsName = ls.loc.ws.name;
            csv.append(String.format(";%s@%s", siteName, wsName));
            graph.append(String.format(";%s@%s", siteName, wsName));
        }
        graph.append(";Всего;\r\n");
        csv.append(";Всего;\r\n");
        FastDateFormat fdf = FastDateFormat.getInstance("yyyy-MM-dd HH:mm");
        for(int h  = 0; h < dailyStat.hourCount; ++h) {
            String date = fdf.format(dailyStat.begin_time + h * hourMS);
            csv.append(date);
            int total = 0;
            for(int l  = 0; l < dailyStat.locCounts.size(); ++l) {
                csv.append(";");
                int count = dailyStat.locCounts.get(l).countsByHour[h];
                total += count;
                csv.append(String.valueOf(count));
            }
            csv.append(";");
            csv.append(String.valueOf(total));
            csv.append("\r\n");
        }
        for(int d  = 0; d < dailyStat.dayCount; ++d) {
            String date = fdf.format(dailyStat.begin_time + d * dayMS);
            graph.append(date);
            int total = 0;
            for(int l  = 0; l < dailyStat.locCounts.size(); ++l) {
                graph.append(";");
                int count = dailyStat.locCounts.get(l).countsByDay[d];
                total += count;
                graph.append(String.valueOf(count));
            }
            graph.append(";");
            graph.append(String.valueOf(total));
            graph.append("\r\n");
        }
        Label csvData = new Label("csv-data", csv.toString());
        csvData.setEscapeModelStrings(false);
        add(csvData);
        Label graphData = new Label("graph-data", graph.toString());
        graphData.setEscapeModelStrings(false);
        add(graphData);
    }
    StringBuilder append(StringBuilder sb, String param, String value) {
        return sb.append(" ").append(param).append("=\"").append(value).append("\"");
    }
    StringBuilder appendLine(StringBuilder sb, int x1, int y1, int x2, int y2, String className) {
        sb.append("<line ");
        append(sb, "x1", String.valueOf(x1));
        append(sb, "y1", String.valueOf(y1));
        append(sb, "x2", String.valueOf(x2));
        append(sb, "y2", String.valueOf(y2));
        if(className != null)
            append(sb, "class", className);
        sb.append("/>");
        return sb;
    }
    public StringBuilder appendText(StringBuilder sb, int x, int y, String text, String className) {
        sb.append("<text ");
        append(sb, "x", String.valueOf(x));
        append(sb, "y", String.valueOf(y));
        if(className != null)
            append(sb, "class", className);
        sb.append(">");
        sb.append(text);
        sb.append("</text>");
        return sb;
    }
    void fillGraphics(DailyStatData stat) {
        int dayWidth = 5;
        int minDays = 14;
        int maxDays = 100;
        int dayCount = Math.min(Math.max(stat.dayCount, minDays), maxDays);
        int graphAreaWidth = dayWidth * dayCount;
        int graphAreaHeight = 100;
        int margin = 10;
        int imageWidth = graphAreaWidth + margin * 4;
        int imageHeight = graphAreaHeight + margin * 2;
        int maxCount = stat.maxDayCount;
        int r = 1;
        maxCount/=  4;
        if(maxCount == 0)
            maxCount = 1;
        while(maxCount > 5) {
            maxCount = (maxCount + 4)/  5;
            r *= 5;
        }
        maxCount *= r * 4;
        int X0 = margin * 3;
        int Y0 = graphAreaHeight + margin;
        LocalDate date =
            Instant.ofEpochMilli(stat.begin_time).atZone(ZoneId.systemDefault()).toLocalDate();
        int beginDOW = date.getDayOfWeek().getValue() - 1;
        StringBuilder sb = new StringBuilder();
        sb.append(
            "<svg xmlns=\"http://www.w3.org/2000/svg\"");
        append(sb, "height", "100%");
        append(sb, "viewbox", String.format("0 0 %d %d", imageWidth, imageHeight));
        sb.append(" >");
        sb.append("<style>");
        sb.append(".val { font: normal 0.5em sans-serif; dominant-baseline: central; text-anchor: end; } ");
        sb.append(".horz-line { stroke: #bbf; stroke-dasharray: 2,2; } ");
        sb.append(".vert-line { stroke: #bbf; stroke-dasharray: 2,2; } ");
        sb.append("</style>");
        sb.append("<rect");
        append(sb, "stroke-width", "1");
        append(sb, "fill", "#f8f8ff");
        append(sb, "stroke", "#0000ff");
        append(sb, "x", "0");
        append(sb, "y", "0");
        append(sb, "width", String.valueOf(imageWidth));
        append(sb, "height", String.valueOf(imageHeight));
        sb.append(" />");
        sb.append("<rect");
        append(sb, "stroke-width", "1");
        append(sb, "fill", "#f0f0ff");
        append(sb, "stroke", "#bbf");
        append(sb, "x", String.valueOf(X0));
        append(sb, "y", String.valueOf(margin));
        append(sb, "width", String.valueOf(graphAreaWidth));
        append(sb, "height", String.valueOf(graphAreaHeight));
        sb.append(" />");
        for(int nd = 7 - beginDOW; nd < dayCount; nd += 7) {
            appendLine(sb,
                    X0 + nd * dayWidth,
                    Y0,
                    X0 + nd * dayWidth,
                    Y0 - graphAreaHeight, "vert-line");
        }
        for(int n = 0; n < 3; ++ n) {
            appendLine(sb,
                    X0,
                    Y0 - graphAreaHeight/  4 * (n + 1),
                    X0 + graphAreaWidth,
                    Y0 - graphAreaHeight/  4 * (n + 1), "horz-line");
        }
        appendText(sb, margin * 2, margin, String.valueOf(maxCount), "val");
        appendText(sb, margin * 2, Y0 - graphAreaHeight/  4, String.valueOf(maxCount/  4), "val");
        appendText(sb, margin * 2, Y0 - graphAreaHeight/  2, String.valueOf(maxCount/  2), "val");
        appendText(sb, margin * 2, Y0 - graphAreaHeight/  4 * 3, String.valueOf(maxCount/  4 * 3), "val");
        appendText(sb, margin * 2, Y0, "0", "val");
        sb.append("<path");
        append(sb, "stroke-width", "1");
        append(sb, "stroke", "#0000ff");
        append(sb, "fill", "#ddf");
        sb.append("d=\"");
        if(stat.maxDayCount != 0) {
            sb.append("M");
            sb.append(String.format("%d %d ", X0, Y0));
            for(int n = 0; n < stat.countsByDay.length; ++n) {
                sb.append("L");
                int x = X0 + n * 2;
                int y = Y0 - ( stat.countsByDay[n] * graphAreaHeight/maxCount);
                sb.append(String.format("%d %d ", x, y));
                if(n == stat.countsByDay.length - 1) {
                    sb.append(String.format("L %d %d ", x, Y0));
                }
            }
        }
        sb.append("\"/>");
	sb.append("</svg>");
        Label g = new Label("graphics", sb.toString());
        g.setEscapeModelStrings(false);
        add(g);
    }
    DailyStatData getDailyStat(ArrayList<Cam> cams) {
        DailyStatData stat = TheApp.getTheApp().getEventsDailyStat(time_begin, (time_end), cams, markAtt, markOk, markReaction, markNoMarks);
        return stat;
    }
    void fillLocations(Form form, RepeatingView wsView, AuthUser user, StatData stat) {
        ArrayList<Integer> allowedSites = user.getSites();
        boolean isAdmin = user.isAdmin();
        AbstractItem totalItem = new AbstractItem("loc-total");
        addCount(totalItem, "ws-count", stat, "total");
        addCount(totalItem, "ws-attentions", stat, "total_attentions");
        addCount(totalItem, "ws-false-alarms", stat, "total_false_alarms");
        addCount(totalItem, "ws-reactions", stat, "total_reactions");
        form.add(totalItem);
        for(Workshop ws : TheApp.getTheApp().config.workshops.workshops) {
            AbstractItem wsItem = new AbstractItem(wsView.newChildId());
            wsItem.add(new Label("ws-name", ws.name));
            StatData.Counts counts = stat.wsCount.get(ws.id);
            addCount(wsItem, "ws-count", counts, "total");
            addCount(wsItem, "ws-attentions", counts, "attentions");
            addCount(wsItem, "ws-false-alarms", counts, "false_alarms");
            addCount(wsItem, "ws-reactions", counts, "reactions");
            RepeatingView sitesView = new RepeatingView("sites");
            wsItem.add(sitesView);
            boolean hasSites = false;
            for(Site site : ws.sites.sites) {
                if(isAdmin || allowedSites.contains(site.id)) {
                    AbstractItem siteItem = new AbstractItem(sitesView.newChildId());
                    sitesView.add(siteItem);
                    siteItem.add(new Label("site-name", site.name));
                    counts = stat.siteCount.get(site.id);
                    addCount(siteItem, "site-count", counts, "total");
                    addCount(siteItem, "site-attentions", counts, "attentions");
                    addCount(siteItem, "site-false-alarms", counts, "false_alarms");
                    addCount(siteItem, "site-reactions", counts, "reactions");
                    AbstractItem cb = new AbstractItem("site-cb");
                    cb.add(new AttributeModifier("data-id", site.id));
                    if(sites.contains(site.id))
                        cb.add(new AttributeModifier("checked", "1"));
                    siteItem.add(cb);
                    hasSites = true;
                }
            }
            if(hasSites)
                wsView.add(wsItem);
        }
    }
    public void getParams(PageParameters params) {
        try {
            StringValue sv = params.get("bd");
            if(!sv.isEmpty()) {
                time_begin = dtFormat.parse(sv.toString()).getTime();
            }
            sv = params.get("ed");
            if(!sv.isEmpty()) {
                time_end = dtFormat.parse(sv.toString()).getTime();
            }
            beginStr = dtFormat.format(time_begin);
            endStr = dtFormat.format(time_end);
            try {
                sv = params.get("s");
                String[] sitesStr = sv.toString().split(",");
                sites = new ArrayList<Integer>();
                for (String number : sitesStr) {
                    sites.add(Integer.parseInt(number.trim()));
                }
            } catch(Exception ex) {
            }
            markAtt = "true".equals(params.get("at").toString());
            markOk = "true".equals(params.get("ok").toString());
            markReaction = "true".equals(params.get("re").toString());
            markNoMarks = "true".equals(params.get("nm").toString());
        } catch(Exception ex) {
            logger.error("", ex);
        }
    }
}
