package slsafety.app;
import gc.video.VideoManager;
import java.io.ByteArrayInputStream;
import java.io.Serializable;
import org.apache.wicket.Page;
import org.apache.wicket.authroles.authentication.AbstractAuthenticatedWebSession;
import org.apache.wicket.authroles.authentication.AuthenticatedWebApplication;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AnnotationsRoleAuthorizationStrategy;
import org.apache.wicket.markup.html.WebPage;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.stream.Collectors;
import org.apache.commons.codec.Encoder;
import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.commons.lang3.time.FastDateFormat;
import org.apache.wicket.RestartResponseException;
import org.apache.wicket.settings.RequestCycleSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.api.EventData;
import slsafety.api.info.Info;
import slsafety.api.info.Rect;
import slsafety.app.config.Cam;
import slsafety.app.config.Config;
import slsafety.app.config.Location;
import slsafety.app.config.Reaction;
import slsafety.app.config.Site;
import slsafety.app.config.User;
import slsafety.app.config.Workshop;
import slsafety.email.EmailSenderTask;
import slsafety.email.Message;
import slsafety.sql.DataBase;
import slsafety.upload.UploadTask;
import slsafety.web.arc.ArcPage;
import slsafety.web.cams.CamsPage;
import slsafety.web.list.ListPage;
import slsafety.web.locations.LocationsPage;
import slsafety.web.login.LoginPage;
import slsafety.web.logout.LogoutPage;
import slsafety.web.reactions.ReactionsPage;
import slsafety.web.settings.SettingsPage;
import slsafety.web.users.UsersPage;
public class TheApp extends AuthenticatedWebApplication {
    static final Logger logger = LoggerFactory.getLogger(TheApp.class);
    public static final boolean OnLinux = true;
    protected static TheApp theApp;
    volatile public Config config;
    public static final long hourMS = 3600L * 1 * 1000;
    public static final long dayMS = 3600L * 24 * 1000;
    private final VideoManager videoManager = new VideoManager();
    public ArrayList<EventData> events = new ArrayList<>();
    public FillRectTask fillRectTask;
    public Thread fillRectThread;
    public EmailSenderTask emailSenderTask;
    public Thread emailSenderThread;
    public UploadTask uploadTask;
    public Thread uploadThread;
    public final static class AppConfig implements Serializable {
        public String getTitle() {
            return "ММК ТБ";
        }
        public String getHeaderString() {
            return "&laquo;ММК: Техника безопасности&raquo;";
        }
        public String getRootPath() {
            if (new File("c:/").exists()) {
                return "c:/slsafety/";
            } else {
                return "/opt/slsafety/";
            }
        }
        public String getConfigFileName() {
            return getRootPath() + "slsafety.cfg";
        }
    }
    private final AppConfig appConfig;
    public TheApp() {
        theApp = this;
        appConfig = new AppConfig();
        Runtime.getRuntime().addShutdownHook(new Thread() {
            @Override
            public void run() {
                logger.debug("Shutting down the service");
                shutdown();
            }
        });
    }
    public AppConfig getAppConfig() {
        return appConfig;
    }
    String getConfigFileName() {
        return appConfig.getConfigFileName();
    }
    public static class AccessDeniedPage extends WebPage {
        private static final long serialVersionUID = 1L;
        public AccessDeniedPage() {
            throw new RestartResponseException(theApp.getSignInPageClass());
        }
    }
    @Override
    public void init() {
        System.out.println("TheApp.init()");
        getRequestCycleSettings().setResponseRequestEncoding("UTF-8");
        getMarkupSettings().setDefaultMarkupEncoding("UTF-8");
        getSecuritySettings().setAuthorizationStrategy(new AnnotationsRoleAuthorizationStrategy(this));
        getRequestCycleSettings().setRenderStrategy(
                RequestCycleSettings.RenderStrategy.ONE_PASS_RENDER);
        config = new Config();
        config.load();
        DataBase.init();
        DataBase.createTables();
        DataBase.checkFields();
        loadDBCams();
        checkDB();
        mountPage("/list", ListPage.class);
        mountPage("/login", LoginPage.class);
        mountPage("/users", UsersPage.class);
        mountPage("/locations", LocationsPage.class);
        mountPage("/cams", CamsPage.class);
        mountPage("/arc", ArcPage.class);
        mountPage("/logout", LogoutPage.class);
        mountPage("/settings", SettingsPage.class);
        mountPage("/reactions", ReactionsPage.class);
        getApplicationSettings().setAccessDeniedPage(AccessDeniedPage.class);
        emailSenderTask = new EmailSenderTask();
        emailSenderThread = new Thread(emailSenderTask);
        emailSenderThread.start();
        uploadTask = new UploadTask();
        uploadThread = new Thread(uploadTask);
        uploadThread.start();
        logger.info("TheApp starting");
    }
    void shutdown() {
        try {
            if(uploadThread != null) {
                uploadThread.interrupt();
                uploadThread.join();
            }
            if(fillRectThread != null) {
                fillRectThread.interrupt();
                fillRectThread.join();
            }
            if(emailSenderThread != null) {
                emailSenderThread.interrupt();
                emailSenderThread.join();
            }
        } catch (InterruptedException ex) {
        }
    }
    @Override
    public void onDestroy() {
        super.onDestroy();
    }
    @Override
    protected Class<? extends WebPage> getSignInPageClass() {
        return LoginPage.class;
    }
    @Override
    protected Class<? extends AbstractAuthenticatedWebSession> getWebSessionClass() {
        return Session.class;
    }
    @Override
    public Class<? extends Page> getHomePage() {
        return ListPage.class;
    }
    public static TheApp getTheApp() {
        return theApp;
    }
    public String getDataPath() {
        return config.params.dataPath;
    }
    public void loadConfig() {
    }
    public void sortEvents() {
        Collections.sort(events, (EventData left, EventData right) -> {
            long diff = left.time - right.time;
            return diff == 0 ? 0 : (diff < 0 ? 1 : -1);
        });
    }
    public void loadEvents() {
        loadEvents(getDataPath());
        sortEvents();
    }
    public void loadEvents(String path) {
        File dir = new File(path);
        File[] list = dir.listFiles();
        if(list != null) {
            for(File f : list) {
                String filename = f.getName().toLowerCase();
                if(f.isDirectory()) {
                    loadEvents(path + f.getName() + "/");
                } else if(filename.endsWith(".xml")) {
                    try {
                        EventData data = EventData.load(f);
                        events.add(data);
                    } catch(Exception ex) {
                        logger.error("", ex);
                    }
                }
            }
        }
    }
    String[] getEmailsForWS(int wsId) {
        HashSet<String> emails = new HashSet<>();
        synchronized(config) {
            for(User u : config.users.users) {
                if(u.email == null || u.email.isEmpty())
                    continue;
                if(!u.wsAdmin && !u.sysAdmin)
                    continue;
                for(Workshop ws : config.workshops.workshops) {
                    if(ws.id == wsId) {
                        for(Site site : ws.sites.sites) {
                            if(u.sites.contains(site.id)) {
                                emails.add(u.email);
                                break;
                            }
                        }
                        break;
                    }
                }
            }
        }
        return emails.toArray(new String[emails.size()]);
    }
    String[] getEmailsForSite(int siteId) {
        HashSet<String> emails = new HashSet<>();
        synchronized(config) {
            for(User u : config.users.users) {
                if(u.email == null || u.email.isEmpty())
                    continue;
                if(!u.wsAdmin && !u.sysAdmin)
                    continue;
                if(u.sites.contains(siteId)) {
                    emails.add(u.email);
                }
            }
        }
        return emails.toArray(new String[emails.size()]);
    }
    void sendEmails(EventData event, byte[] image) {
        Message msg = new Message();
        String[] emails = null;
        Location loc = null;
        synchronized(config) {
            if(config.email == null || config.email.host == null || config.email.host.isEmpty())
                return;
            loc = getLocationByCamId(event.cam_id);
            if(loc == null || loc.ws == null)
                return;
            emails = getEmailsForSite(loc.site.id);
            msg.subject = String.format(String.format("Новое событие: %s@%s",
                    loc.site.name, loc.ws.name));
            msg.from = config.email.from;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Новое событие<br><br>");
        sb.append("Время: <b>")
                .append(FastDateFormat.getInstance("yyyy-MM-dd HH:mm:ss").format(event.time))
                .append("</b><br>");
        sb.append("Площадка: <b>")
                .append(StringEscapeUtils.escapeHtml4(loc.site.name))
                .append("</b><br>");
        sb.append("Цех: <b>")
                .append(StringEscapeUtils.escapeHtml4(loc.ws.name))
                .append("</b><br><br><div style='border-bottom: 1px solid black;'></div>");
        msg.content = sb.toString();
        msg.image = image;
        if(emails.length != 0) {
            logger.info("Sending email notificatios. Count: {}", emails.length);
            for(String to : emails) {
                Message m = msg.clone();
                m.to = to;
                emailSenderTask.addMessage(m);
            }
        }
    }
    public void addEvent(EventData event, byte[] image) throws SQLException {
        logger.info("New event");
        synchronized(config) {
            try(Connection conn = DataBase.getConn()) {
                String sql = "INSERT INTO events (time, cam_id, x, y, w, h, z_x, z_y, z_w, z_h) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?);";
                try(PreparedStatement stm = conn.prepareStatement(sql)) {
                    int n = 0;
                    stm.setLong(++n, event.time);
                    stm.setInt(++n, event.cam_id);
                    if(event.rcObj == null) {
                        stm.setNull(++n, Types.INTEGER);
                        stm.setNull(++n, Types.INTEGER);
                        stm.setNull(++n, Types.INTEGER);
                        stm.setNull(++n, Types.INTEGER);
                    } else {
                        stm.setInt(++n, event.rcObj.x);
                        stm.setInt(++n, event.rcObj.y);
                        stm.setInt(++n, event.rcObj.width);
                        stm.setInt(++n, event.rcObj.height);
                    }
                    if(event.rcZone == null) {
                        stm.setNull(++n, Types.INTEGER);
                        stm.setNull(++n, Types.INTEGER);
                        stm.setNull(++n, Types.INTEGER);
                        stm.setNull(++n, Types.INTEGER);
                    } else {
                        stm.setInt(++n, event.rcZone.x);
                        stm.setInt(++n, event.rcZone.y);
                        stm.setInt(++n, event.rcZone.width);
                        stm.setInt(++n, event.rcZone.height);
                    }
                    stm.execute();
                }
            }
        }
        sendEmails(event, image);
    }
    public Config getConfig() {
        return config;
    }
    public static Location getLocationByCamId(Config config, int cam_id) {
        Cam cam = config.cams.getById(cam_id);
        if(cam != null) {
            for (Workshop workshop : config.workshops.workshops) {
                for(Site site: workshop.sites.sites) {
                    if (site.id == cam.site_id) {
                        Location loc = new Location();
                        loc.cam = cam;
                        loc.ws = workshop;
                        loc.site = site;
                        return loc;
                    }
                }
            }
        }
        return null;
    }
    public Location getLocationByCamId(int cam_id) {
        return getLocationByCamId(config, cam_id);
    }
    public int getCamId(Info info) throws SQLException {
        synchronized(config) {
            for(Cam cam : config.cams.cams) {
                if(cam.mk.equals(info.moniker)) {
                    return cam.cam_id;
                }
            }
            Cam cam = config.cams.addNew();
            cam.mk = info.moniker;
            cam.name = info.camera;
            cam.mk_hash = info.monikerhash;
            try(Connection conn = DataBase.getConn()) {
                String sql =
                        "INSERT INTO cams (name, mk, mk_hash)"
                        + " VALUES (?, ?, ?)"
                        + " ON CONFLICT(mk) DO UPDATE SET mk_hash=excluded.mk_hash"
                        + " RETURNING cam_id";
                try(PreparedStatement stm = conn.prepareStatement(sql)) {
                    int n = 0;
                    stm.setString(++n, info.camera);
                    stm.setString(++n, info.moniker);
                    stm.setString(++n, info.monikerhash);
                    ResultSet rs = stm.executeQuery();
                    rs.next();
                    cam.cam_id = rs.getInt("cam_id");
                    config.cams.addCam(cam);
                    return cam.cam_id;
                }
            }
        }
    }
    public Cam getCam(AuthUser user, int cam_id) {
        ArrayList<Cam> cams = getAllowedCams(user, null);
        for(Cam cam : cams) {
            if(cam.cam_id == cam_id)
                return cam;
        }
        return null;
    }
    public ArrayList<Cam> getAllowedCams(AuthUser user, ArrayList<Integer> selectedSites) {
        ArrayList<Cam> cams = getAllCams();
        ArrayList<Cam> allowedCams = new ArrayList<>();
        ArrayList<Integer> allowedSites = user.getSites();
        boolean isAdmin = user.isAdmin();
        for(Cam cam : cams) {
            if((isAdmin || allowedSites.contains(cam.site_id)) &&
                    (selectedSites == null || selectedSites.isEmpty() || selectedSites.contains(cam.site_id))) {
                allowedCams.add(cam);
            }
        }
        return allowedCams;
    }
    public ArrayList<Cam> getAllCams() {
        ArrayList<Cam> cams = new ArrayList<>();
        try(Connection conn = DataBase.getConn()) {
            String sql = "SELECT * FROM cams";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                ResultSet rs = stm.executeQuery();
                while(rs.next()) {
                    Cam cam = new Cam();
                    cam.load(rs);
                    cams.add(cam);
                }
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
        return cams;
    }
    public EventData getEvent(long eventId, AuthUser user) {
        ArrayList<Cam> cams = getAllowedCams(user, null);
        String camList = cams.stream()
            .map(n -> String.valueOf(n.cam_id))
            .collect(Collectors.joining(","));
        String sql = String.format("SELECT * FROM events LEFT JOIN reactions using (reaction_id) WHERE event_id=%d", eventId);
        if(!user.isAdmin())
            sql += String.format(" AND cam_id IN (%s)", camList);
        try(Connection conn = DataBase.getConn()) {
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                ResultSet rs = stm.executeQuery();
                if(rs.next()) {
                    EventData event = new EventData();
                    event.load(rs);
                    return event;
                }
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
        return null;
    }
    public DailyStatData getEventsDailyStat(long beginTime, long endTime, ArrayList<Cam> cams, boolean markAtt, boolean markOk, boolean markReaction, boolean markNoMarks) {
        DailyStatData stat = new DailyStatData();
        stat.begin_time = beginTime;
        stat.end_time = endTime;
        String camList = cams.stream()
            .map(n -> String.valueOf(n.cam_id))
            .collect(Collectors.joining(","));
        int mark = (markAtt ? 1 : 0) | (markOk ? 2 : 0);
        String markStr = "";
        if(mark != 0)
            markStr += String.format(" AND mark & %d", mark);
        if(markReaction)
            markStr += String.format(" AND coalesce(reaction_id, 0) != 0");
        if(markNoMarks)
            markStr += String.format(" AND coalesce(reaction_id, 0) = 0 and coalesce(mark, 0) = 0");
        int beginDay = (int)(beginTime/  dayMS);
        int endDay = (int)(endTime/  dayMS + 1);
        int dayCount = stat.dayCount = endDay - beginDay;
        if(dayCount < 1)
            dayCount = 1;
        int beginHour = (int)(beginTime/  hourMS);
        int endHour = (int)(endTime/  hourMS + 1);
        int hourCount = stat.hourCount = endHour - beginHour;
        if(hourCount < 1)
            hourCount = 1;
        stat.countsByDay = new int[dayCount];
        stat.countsByHour = new int[hourCount];
        HashMap<Integer, LocStat> site2stat = new HashMap<>();
        try(Connection conn = DataBase.getConn()) {
            String sql = String.format(
                    "SELECT count(*) cnt, (time - %d) / (1 * 3600 * 1000) d, cam_id FROM events LEFT JOIN reactions USING (reaction_id)"
                    + " WHERE time >= %d AND time < %d"
                    + " AND cam_id IN (%s)"
                    + " %s"
                    + " GROUP by 2,3"
                    + " ORDER by 2,3",
                    beginTime, beginTime, endTime,
                    camList,
                    markStr);
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                ResultSet rs = stm.executeQuery();
                while(rs.next()) {
                    int hour = rs.getInt("d");
                    int day = hour/  24;
                    int count = rs.getInt("cnt");
                    stat.countsByHour[hour] += count;
                    stat.countsByDay[day] += count;
                    int cam_id = rs.getInt("cam_id");
                    stat.maxDayCount = Math.max(stat.maxDayCount, stat.countsByDay[day]);
                    stat.maxHourCount = Math.max(stat.maxHourCount, stat.countsByHour[hour]);
                    Cam cam = config.cams.getById(cam_id);
                    LocStat ls = site2stat.get(cam.site_id);
                    if(ls == null) {
                        Location loc = getLocationByCamId(cam_id);
                        if(loc == null)
                            continue;
                        ls = new LocStat();
                        ls.loc = loc;
                        ls.countsByDay = new int[dayCount];
                        ls.countsByHour = new int[hourCount];
                        site2stat.put(cam.site_id, ls);
                    }
                    ls.countsByHour[hour] += count;
                    ls.countsByDay[day] += count;
                }
                stat.locCounts = new ArrayList<>(site2stat.values());
                Collections.sort(stat.locCounts, (LocStat left, LocStat right) -> {
                    int cmp = left.loc.ws.name.compareTo(right.loc.ws.name);
                    if(cmp != 0)
                        return cmp;
                    return left.loc.site.name.compareTo(right.loc.site.name);
                });
            }
        } catch (SQLException ex) {
            logger.error("", ex);
        }
        return stat;
    }
    public StatData getEventsStat(long beginTime, long endTime, ArrayList<Cam> cams, boolean markAtt, boolean markOk, boolean markReaction, boolean markNoMarks) {
        StatData stat = new StatData();
        String camList = cams.stream()
            .map(n -> String.valueOf(n.cam_id))
            .collect(Collectors.joining(","));
        int mark = (markAtt ? 1 : 0) | (markOk ? 2 : 0);
        String markStr = "";
        if(mark != 0)
            markStr += String.format(" AND mark & %d", mark);
        if(markReaction)
            markStr += String.format(" AND coalesce(reaction_id, 0) != 0");
        if(markNoMarks)
            markStr += String.format(" AND coalesce(reaction_id, 0) = 0 AND coalesce(mark, 0) = 0");
        try(Connection conn = DataBase.getConn()) {
            String sql = String.format(
                    "SELECT cam_id, mark, reaction_id FROM events"
                    + " WHERE time >= %d AND time < %d"
                    + " AND cam_id IN (%s)"
                    + " %s",
                    beginTime, endTime,
                    camList, markStr);
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                ResultSet rs = stm.executeQuery();
                while(rs.next()) {
                    ++stat.total;
                    int cam_id = rs.getInt("cam_id");
                    Location loc = theApp.getLocationByCamId(cam_id);
                    if(loc != null) {
                        StatData.Counts wsCounts = stat.wsCount.get(loc.ws.id);
                        if(wsCounts == null) {
                            wsCounts = new StatData.Counts();
                            stat.wsCount.put(loc.ws.id, wsCounts);
                        }
                        StatData.Counts siteCounts = stat.siteCount.get(loc.site.id);
                        if(siteCounts == null) {
                            siteCounts = new StatData.Counts();
                            stat.siteCount.put(loc.site.id, siteCounts);
                        }
                        ++wsCounts.total;
                        ++siteCounts.total;
                        mark = rs.getInt("mark");
                        if((mark & 2) != 0) {
                            ++stat.total_false_alarms;
                            ++wsCounts.false_alarms;
                            ++siteCounts.false_alarms;
                        }
                        if((mark & 1) != 0) {
                            ++stat.total_attentions;
                            ++wsCounts.attentions;
                            ++siteCounts.attentions;
                        }
                        int reaction = rs.getInt("reaction_id");
                        if(reaction != 0) {
                            ++stat.total_reactions;
                            ++wsCounts.reactions;
                            ++siteCounts.reactions;
                        }
                        if(reaction == 0 && mark == 0) {
                            ++stat.total_no_marks;
                            ++wsCounts.no_marks;
                            ++siteCounts.no_marks;
                        }
                    }
                }
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
        return stat;
    }
    public void setCamSite(int cam_id, int site_id) throws SQLException {
        try(Connection conn = DataBase.getConn()) {
            String sql = "UPDATE cams SET site_id=? WHERE cam_id=?";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                int n = 0;
                stm.setInt(++n, site_id);
                stm.setInt(++n, cam_id);
                stm.execute();
            }
        }
    }
    public void removeCamsFromSite(int site_id) throws SQLException {
        try(Connection conn = DataBase.getConn()) {
            String sql = "UPDATE cams SET site_id=0 WHERE site_id=?";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                int n = 0;
                stm.setInt(++n, site_id);
                stm.execute();
            }
        }
    }
    public ArrayList<EventData> getEvents(
            long beginTime, long endTime,
            ArrayList<Cam> cams,
            boolean markAtt, boolean markOk, boolean markReaction, boolean markNoMarks,
            int ipp, int page) {
        String camList = cams.stream()
            .map(n -> String.valueOf(n.cam_id))
            .collect(Collectors.joining(","));
        ArrayList<EventData> events = new ArrayList<>();
        int mark = (markAtt ? 1 : 0) | (markOk ? 2 : 0);
        String markStr = "";
        if(mark != 0)
            markStr += String.format(" AND mark & %d", mark);
        if(markReaction)
            markStr += " AND coalesce(reaction_id, 0) != 0";
        if(markNoMarks)
            markStr += " AND coalesce(reaction_id, 0) = 0 AND coalesce(mark, 0) = 0";
        try(Connection conn = DataBase.getConn()) {
            String sql = String.format(
                    "SELECT * FROM events LEFT JOIN reactions using (reaction_id)"
                    + " WHERE time >= %d AND time < %d"
                    + " AND cam_id IN (%s)"
                    + " %s"
                    + " ORDER BY time DESC"
                    + " LIMIT %d"
                    + " OFFSET %d",
                    beginTime, endTime,
                    camList,
                    markStr,
                    ipp, ipp * (page - 1));
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                ResultSet rs = stm.executeQuery();
                while(rs.next()) {
                    EventData event = new EventData();
                    event.load(rs);
                    events.add(event);
                }
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
        return events;
    }
    void loadDBCams() {
        config.cams.cams.clear();
        config.cams.maxId = 0;
        try(Connection conn = DataBase.getConn()) {
            String sql = "SELECT * FROM cams ORDER BY cam_id";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                ResultSet rs = stm.executeQuery();
                while(rs.next()) {
                    Cam cam = new Cam();
                    cam.load(rs);
                    config.cams.addCam(cam);
                }
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
    }
    boolean checkField(Connection conn, String table, String field, String type) {
        String sql = "select name from pragma_table_info(?) where name=?";
        try(PreparedStatement stm = conn.prepareStatement(sql)) {
            int nf = 0;
            stm.setString(++nf, table);
            stm.setString(++nf, field);
            ResultSet rs = stm.executeQuery();
            if(rs.next()) {
                return true;
            }
            logger.debug(String.format("В таблице %s отсутствует поле %s", table, field));
            sql = String.format("alter table %s add column %s %s", table, field, type);
            DataBase.exec(conn, sql);
            logger.debug(String.format("В таблице %s добавлено поле %s %s", table, field, type));
        } catch (SQLException ex) {
            logger.error("", ex);
            return false;
        }
        return true;
    }
    void checkDB() {
        try(Connection conn = DataBase.getConn()) {
            checkField(conn, "events", "x", "int");
            checkField(conn, "events", "y", "int");
            checkField(conn, "events", "w", "int");
            checkField(conn, "events", "h", "int");
            checkField(conn, "events", "mark", "int");
            checkField(conn, "events", "reaction_id", "int");
            checkField(conn, "cams", "host", "text");
            checkField(conn, "cams", "user", "text");
            checkField(conn, "cams", "pass", "text");
            checkField(conn, "cams", "standby", "boolean");
            checkField(conn, "events", "z_x", "int");
            checkField(conn, "events", "z_y", "int");
            checkField(conn, "events", "z_w", "int");
            checkField(conn, "events", "z_h", "int");
        } catch(SQLException ex) {
            logger.error("", ex);
        }
    }
    public boolean addMark(long id, int m) {
        String sql = "UPDATE events SET mark=coalesce(mark, 0) | ? WHERE event_id=?";
        try(Connection conn = DataBase.getConn()) {
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                int nf = 0;
                stm.setInt(++nf, m);
                stm.setLong(++nf, id);
                stm.execute();
                return true;
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
        return false;
    }
    public boolean clearMark(long id, int m) {
        String sql = "UPDATE events SET mark = nullif(mark & ~?, 0) WHERE event_id=?";
        try(Connection conn = DataBase.getConn()) {
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                int nf = 0;
                stm.setInt(++nf, m);
                stm.setLong(++nf, id);
                stm.execute();
                return true;
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
        return false;
    }
    public void updateCam(Cam cam) {
        try(Connection conn = DataBase.getConn()) {
            String sql = "UPDATE cams SET host=?, user=?, pass=?, standby=?, va_id=? WHERE cam_id=?";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                int nf = 0;
                stm.setString(++nf, cam.host);
                stm.setString(++nf, cam.user);
                stm.setString(++nf, cam.pass);
                stm.setBoolean(++nf, cam.standby);
                stm.setInt(++nf, cam.va_id);
                stm.setInt(++nf, cam.cam_id);
                stm.execute();
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
    }
    public VideoManager getVideoManager() {
        return videoManager;
    }
    public ArrayList<Reaction> getReactions() {
        ArrayList<Reaction> reactions = new ArrayList<>();
        try(Connection conn = DataBase.getConn()) {
            String sql = "SELECT * FROM reactions ORDER BY name";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                ResultSet rs = stm.executeQuery();
                while(rs.next()) {
                    reactions.add(new Reaction(rs.getInt("reaction_id"), rs.getString("name"), rs.getString("comment")));
                }
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
        return reactions;
    }
    public boolean addReaction(Reaction reaction) {
        try(Connection conn = DataBase.getConn()) {
            String sql = "INSERT INTO reactions (name, comment) values (?, ?)";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                int nf = 0;
                stm.setString(++nf, reaction.name);
                stm.setString(++nf, reaction.comment);
                stm.execute();
            }
            return true;
        } catch(SQLException ex) {
            logger.error("", ex);
        }
        return false;
    }
    public boolean updateReaction(Reaction reaction) {
        try(Connection conn = DataBase.getConn()) {
            String sql = "UPDATE reactions SET name=?, comment=? WHERE reaction_id=?";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                int nf = 0;
                stm.setString(++nf, reaction.name);
                stm.setString(++nf, reaction.comment);
                stm.setInt(++nf, reaction.id);
                stm.execute();
            }
            return true;
        } catch(SQLException ex) {
            logger.error("", ex);
        }
        return false;
    }
    public void delReaction(int reaction_id) {
        try(Connection conn = DataBase.getConn()) {
            String sql = "DELETE FROM reactions WHERE reaction_id=?";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                int nf = 0;
                stm.setInt(++nf, reaction_id);
                stm.execute();
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
    }
    public String setReaction(long event_id, int reaction_id) {
        String name = null;
        try(Connection conn = DataBase.getConn()) {
            String sql = String.format("UPDATE events SET reaction_id=%d WHERE event_id=%d RETURNING (SELECT name FROM reactions WHERE reaction_id=%d) AS name",
                    reaction_id, event_id, reaction_id);
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                ResultSet rs = stm.executeQuery();
                if(rs.next()) {
                    name = rs.getString("name");
                    if(name == null)
                        name = "";
                }
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
        return name;
    }
}
