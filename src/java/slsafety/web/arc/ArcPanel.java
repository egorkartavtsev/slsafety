package slsafety.web.arc;
import gc.Camera;
import gc.Server;
import gc.User;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.request.IRequestParameters;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.util.string.StringValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.api.EventData;
import slsafety.app.AuthUser;
import slsafety.app.Session;
import slsafety.app.TheApp;
import slsafety.app.config.Cam;
import slsafety.app.config.Config;
public class ArcPanel extends Panel {
    public static final Logger logger = LoggerFactory.getLogger(ArcPanel.class);
    ArcVideoPanel arcVideoPanel;
    static Pattern arcRegEx = Pattern.compile(
            "(http://)?(([^:]?):([^@]?)@)?([^:]+)(:(([0-9]+)))?(/(.+))?");
    ArcCam[] arcCams = new ArcCam[1];
    public ArcPanel(String id) {
        super(id);
        TheApp theApp = TheApp.getTheApp();
        String jsArc =
                "var arcdtBegin = new Date().getTime() - 1000 * 10 * 60;\n" +
                "var arcdtEnd = new Date().getTime();";
        IRequestParameters params = RequestCycle.get().getRequest().getRequestParameters();
        StringValue tidVal = params.getParameterValue("eid");
        long eid = tidVal.toLong(0);
        if(eid != 0) {
            try {
                AuthUser user = Session.get(this).getUser();
                EventData e = theApp.getEvent(eid, user);
                if(e != null) {
                    int beforeSec = 10;
                    jsArc = String.format("var arcdtBegin=%d; var arcdtEnd=%d;",
                            e.time - 1000 * beforeSec,
                            e.time + 1000 * beforeSec
                    );
                    Cam cam = theApp.getCam(user, e.cam_id);
                    findCam(cam);
                }
            } catch(Exception ex) {
                logger.error("", ex);
            }
        }
        add(new Label("jsArc", jsArc));
        arcVideoPanel = new ArcVideoPanel("arc_video_panel");
        arcVideoPanel.setOutputMarkupPlaceholderTag(true);
        arcVideoPanel.setCams(arcCams);
        add(arcVideoPanel);
    }
    void findCam(Cam cam) {
        String arc = cam.host;
        Matcher m = arcRegEx.matcher(arc);
        if (!m.matches())
            return;
        String proto = m.group(1);
        String auth = m.group(2);
        String login = m.group(3);
        String pass = m.group(4);
        String server = m.group(5);
        String serverPort = m.group(8);
        String mk = m.group(10);
        if (auth == null) {
            login = cam.user;
            pass = cam.pass;
        }
        int port = 3107;
        if (server == null) {
            server = cam.host;
            String parts[] = server.split(":");
            if (parts.length == 2) {
                server = parts[0];
                try {
                    port = Integer.parseInt(parts[1]);
                } catch (Exception ex) {
                }
            }
        } else {
            port = Integer.parseInt(serverPort);
        }
        ArcCam arcCam = new ArcCam(
                new User(login, pass),
                new Camera(new Server(server, port), cam.mk_hash));
        arcCams[0] = arcCam;
        try {
            String[] arcMks = ArcVideoPanel.findCamsInArc(arcCams, cam.standby);
            for(int n = 0; n < arcCams.length; ++n) {
                arcCams[n].cam = new Camera(arcCams[n].cam.getServer(), arcMks[n]);
            }
        } catch(Exception ex) {
            logger.error("", ex);
        }
    }
    public void setCamera(Camera camera) {
    }
    public void setUser(User user) {
    }
    public void startArc(AjaxRequestTarget art, Cam cam) {
        art.appendJavaScript("showArc('" + cam.name + "');");
    }
    public void start(AjaxRequestTarget art, Cam cam) {
        startArc(art, cam);
    }
}
