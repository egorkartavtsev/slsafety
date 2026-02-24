package slsafety.upload;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import gc.util.ImageUtils;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import org.apache.commons.lang3.time.FastDateFormat;
import org.apache.http.Header;
import org.apache.http.HttpEntity;
import org.apache.http.HttpStatus;
import org.apache.http.NameValuePair;
import org.apache.http.StatusLine;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpPut;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.api.info.Rect;
import slsafety.app.TheApp;
import slsafety.app.config.Config;
import slsafety.app.config.Location;
import slsafety.sql.DataBase;
public class UploadTask implements Runnable {
    public static final Logger logger = LoggerFactory.getLogger(UploadTask.class);
    public static final int OBJ_LABEL = 0;
    public static final int ZONE_LABEL = 1;
    public static class ResponseException extends Exception {
        public int responseCode = 0;
        public ResponseException() {
            super();
        }
        public ResponseException(String message) {
            super(message);
        }
        public ResponseException(int responseCode) {
            super(String.format("ResponseCode: %d", responseCode));
            this.responseCode = responseCode;
        }
    }
    public static class UploadData {
        public byte[] img_bytes;
        public String img_key;
        public int camera_id;
        public int scenario_id;
        public long time;
        public Rect objRect;
        public Rect zoneRect;
        public float confidence;
        public int objLabel;
    };
    public static class RndCamState {
        public Integer status_code;
        public String message;
        public boolean active;
    }
    public static class RndCam {
        public Integer project_id;
        public String source;
        public String name;
        public Boolean is_external;
        public Boolean is_enabled;
        public String login;
        public String password;
        public String type;
        public Integer id;
        public RndCamState state;
    }
    public static class RndBindAddData {
        public String lines = "";
    }
    public static class RndBind {
        public Integer camera_id;
        public Integer scenario_id;
        public Float fps = 1.f;
        public RndBindAddData add_data = new RndBindAddData();
    }
    public static StringBuilder append(StringBuilder sb, String param, String value) {
        sb.append("\"").append(param).append("\": \"").append(value).append("\"");
        return sb;
    }
    public static StringBuilder append(StringBuilder sb, String param, int value) {
        sb.append("\"").append(param).append("\": ").append(value);
        return sb;
    }
    public static StringBuilder append(StringBuilder sb, String param, float value) {
        sb.append("\"").append(param).append("\": ").append(String.format(Locale.US, "%.2f", value));
        return sb;
    }
    public static String createGUID() {
        return java.util.UUID.randomUUID().toString();
    }
    public static String makeJson(UploadData data) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        append(sb, "img_key", data.img_key).append(", ");
        sb.append("\"add_data\": {\"bboxes\": [");
        boolean first = true;
        Rect r = data.objRect;
        if(!first)
            sb.append(",");
        sb.append("[");
        sb.append(r.x).append(", ");
        sb.append(r.y).append(", ");
        sb.append(r.width).append(", ");
        sb.append(r.height).append(", ");
        sb.append(data.confidence).append(", ");
        sb.append(data.objLabel);
        sb.append("]");
        first = false;
        if(data.zoneRect != null) {
            if(!first)
                sb.append(",");
            r = data.zoneRect;
            sb.append("[");
            sb.append(r.x).append(", ");
            sb.append(r.y).append(", ");
            sb.append(r.width).append(", ");
            sb.append(r.height).append(", ");
            sb.append(1.f).append(", ");
            sb.append(ZONE_LABEL);
            sb.append("]");
            first = false;
        }
        sb.append("]},");
        append(sb, "scenario_id", data.scenario_id).append(", ");
        append(sb, "img_bytes", data.img_bytes == null ? "" : Base64.getEncoder().encodeToString(data.img_bytes)).append(", ");
        append(sb, "camera_id", data.camera_id).append(", ");
        append(sb, "time", FastDateFormat.getInstance("yyyy-MM-dd HH:mm:ss.SSS", TimeZone.getTimeZone("UTC")).format(data.time));
        sb.append("}\n");
        return sb.toString();
    }
    public static int send(String host, UploadData data) throws IOException {
        try(CloseableHttpClient client = HttpClients.createDefault()) {
            HttpPost post = new HttpPost(String.format("http://%s/video/incoming_frame", host));
            String json = makeJson(data);
            StringEntity entity = new StringEntity(json, "UTF-8");
            post.setEntity(entity);
            post.setHeader("Content-type", "application/json");
            try(CloseableHttpResponse response = (CloseableHttpResponse) client.execute(post)) {
                Header[] headers = response.getAllHeaders();
                StatusLine statusLine = response.getStatusLine();
                final int statusCode = response.getStatusLine().getStatusCode();
                HttpEntity respEnt = response.getEntity();
                String charset = EntityUtils.getContentCharSet(respEnt);
                String responseText = EntityUtils.toString(respEnt, charset);
                return statusCode;
            }
        }
    }
    public static String getBaseFileName(ResultSet rs, Config config) throws SQLException {
        long time = rs.getLong("time");
        int cam_id = rs.getInt("cam_id");
        String dirName = config.params.dataPath + FastDateFormat.getInstance("/yyyy/MM/dd/", TimeZone.getTimeZone("UTC")).format(time);
        String baseName = String.format("%d-%03d", time, cam_id);
        String fileName = String.format("%s/%s", dirName, baseName);
        return fileName;
    }
    public static byte[] loadImage(ResultSet rs, Config config) throws SQLException {
        String fileName = getBaseFileName(rs, config) + ".jpg";
        try {
            return Files.readAllBytes(new File(fileName).toPath());
        } catch (IOException ex) {
            return null;
        }
    }
    public static UploadData getUploadData(ResultSet rs, int va_id, Config config) throws SQLException {
        UploadData data = new UploadData();
        data.img_bytes = loadImage(rs, config);
        if(data.img_bytes != null) {
            try (ByteArrayInputStream bais = new ByteArrayInputStream(data.img_bytes)) {
                Dimension dim = ImageUtils.getImageSize(bais);
                data.objRect = new Rect(rs.getInt("x") * dim.width/  100, rs.getInt("y") * dim.height/  100, rs.getInt("w") * dim.width/  100, rs.getInt("h") * dim.height/  100);
                data.zoneRect = new Rect(rs.getInt("z_x") * dim.width/  100, rs.getInt("z_y") * dim.height/  100, rs.getInt("z_w") * dim.width/  100, rs.getInt("z_h") * dim.height/  100);
            } catch (Exception ex) {
                data.img_bytes = null;
            }
        }
        data.camera_id = va_id;
        data.confidence = 1.f;
        data.time = rs.getLong("time");
        data.objLabel = OBJ_LABEL;
        data.scenario_id = config.upload.scenario_id;
        data.img_key = createGUID();
        return data;
    }
    void saveLastEventId(Connection conn, long id) throws SQLException {
        String sql = "INSERT INTO params (param, value) VALUES ('upload.last_event_id', ?) ON CONFLICT DO UPDATE SET value=EXCLUDED.value";
        try(PreparedStatement stm = conn.prepareStatement(sql)) {
            int nf = 0;
            stm.setLong(++nf, id);
            stm.execute();
        }
    }
    boolean have(String param) {
        return param != null && !param.isEmpty();
    }
    @Override
    public void run() {
        String token = null;
        boolean camsCreated = false;
        boolean lastSendOK = true;
        boolean noConfigReported = false;
        logger.info("Upload task started");
        String sql =
                "SELECT * FROM events"
                + " LEFT JOIN cams USING (cam_id)"
                + " WHERE true"
                + " AND event_id > coalesce((SELECT CAST(value AS INTEGER) FROM params WHERE param='upload.last_event_id'), 1)"
                + " AND time >= (unixepoch() - 3600 * 24) * 1000"
                + " ORDER BY event_id";
        try {
            for(; !Thread.currentThread().isInterrupted(); Thread.sleep(10_000)) {
                Config config = TheApp.getTheApp().config;
                if(config.upload == null || !have(config.upload.host)) {
                    if(noConfigReported) {
                        logger.info("Upload is not configured");
                        noConfigReported = true;
                    }
                    continue;
                }
                noConfigReported = false;
                if(!camsCreated) {
                    if(!have(config.upload.login) || !have(config.upload.password)) {
                        logger.info("Not enought data for authorization");
                    } else {
                        if(token == null) {
                            token = getToken(config.upload.host_ctrl, config.upload.login, config.upload.password);
                            logger.info("Got auth token");
                        }
                        if(token == null) {
                            logger.info("Failed to get auth token");
                        } else {
                            try {
                                createCams(token, config);
                                camsCreated = true;
                            } catch(ResponseException ex) {
                                token = null;
                                continue;
                            } catch (IOException | SQLException ex) {
                                logger.error("", ex);
                            }
                        }
                    }
                }
                try(Connection conn = DataBase.getConn()) {
                    try(PreparedStatement stm = conn.prepareStatement(sql)) {
                        ResultSet rs = stm.executeQuery();
                        rs:
                        while(rs.next()) {
                            int cam_id = rs.getInt("cam_id");
                            int va_id = rs.getInt("va_id");
                            if(va_id == 0 && token != null) {
                                Location loc = TheApp.getTheApp().getLocationByCamId(cam_id);
                                if(loc == null)
                                    continue;
                                try {
                                    RndCam rndCam = createCam(token, config, loc);
                                    va_id = rndCam.id;
                                    updateCamBinding(conn, cam_id, va_id);
                                } catch(ResponseException ex) {
                                    if(ex.responseCode == HttpStatus.SC_UNAUTHORIZED) {
                                        token = null;
                                        break;
                                    }
                                }
                            }
                            if(va_id != 0) {
                                UploadData data = getUploadData(rs, va_id, config);
                                if(data.img_bytes == null || data.img_bytes.length == 0)
                                    continue;
                                int statusCode = send(config.upload.host, data);
                                if(statusCode == 202) {
                                    saveLastEventId(conn, rs.getLong("event_id"));
                                    lastSendOK = true;
                                } else {
                                    if(lastSendOK) {
                                        logger.error("Wrong status code: {}", statusCode);
                                        lastSendOK = false;
                                    }
                                    break rs;
                                }
                            }
                        }
                    }
                } catch(SQLException | IOException ex) {
                    if(lastSendOK) {
                        logger.error("", ex);
                        lastSendOK = false;
                    }
                }
            }
        } catch(InterruptedException ex) {
        }
    }
    public static String getToken(String host, String user, String pass) {
        try(CloseableHttpClient client = HttpClients.createDefault()) {
            HttpPost post = new HttpPost(String.format("http://%s/login/", host));
            final List<NameValuePair> params = new ArrayList<NameValuePair>();
            params.add(new BasicNameValuePair("username", user));
            params.add(new BasicNameValuePair("password", pass));
            post.setEntity(new UrlEncodedFormEntity(params));
            try(CloseableHttpResponse response = (CloseableHttpResponse) client.execute(post)) {
                Header[] headers = response.getAllHeaders();
                StatusLine statusLine = response.getStatusLine();
                final int statusCode = response.getStatusLine().getStatusCode();
                if(statusCode/  100 == 2) {
                    HttpEntity respEnt = response.getEntity();
                    String charset = EntityUtils.getContentCharSet(respEnt);
                    String jsonStr = EntityUtils.toString(respEnt, charset);
                    if(!jsonStr.isEmpty()) {
                        JSONObject json = new JSONObject(jsonStr);
                        String access_token = json.getString("access_token");
                        return access_token;
                    }
                }
            }
        } catch(Exception ex) {
            logger.error("", ex);
        }
        return null;
    }
    public static ArrayList<RndCam> getCamList(String host, int projectId, String token) throws IOException, ResponseException {
        try(CloseableHttpClient client = HttpClients.createDefault()) {
            HttpGet req = new HttpGet(String.format("http://%s/projects/%d/cameras", host, projectId));
            req.addHeader("Authorization", String.format("Bearer %s", token));
            try(CloseableHttpResponse response = (CloseableHttpResponse) client.execute(req)) {
                Header[] headers = response.getAllHeaders();
                StatusLine statusLine = response.getStatusLine();
                final int statusCode = response.getStatusLine().getStatusCode();
                if(statusCode/  100 == 2) {
                    HttpEntity respEnt = response.getEntity();
                    String charset = EntityUtils.getContentCharSet(respEnt);
                    String jsonStr = EntityUtils.toString(respEnt, charset);
                    if(!jsonStr.isEmpty()) {
                        Gson gson = new GsonBuilder().create();
                        Type listType = new TypeToken<ArrayList<RndCam>>(){}.getType();
                        ArrayList cams = gson.fromJson(jsonStr, listType);
                        return cams;
                    }
                } else
                    throw new ResponseException(statusCode);
            }
        }
        return null;
    }
    public static ArrayList<RndBind> getBindings(String host, int projectId, String token) {
        try(CloseableHttpClient client = HttpClients.createDefault()) {
            HttpGet req = new HttpGet(String.format("http://%s/projects/%d/camera_bindings", host, projectId));
            req.addHeader("Authorization", String.format("Bearer %s", token));
            try(CloseableHttpResponse response = (CloseableHttpResponse) client.execute(req)) {
                Header[] headers = response.getAllHeaders();
                StatusLine statusLine = response.getStatusLine();
                final int statusCode = response.getStatusLine().getStatusCode();
                if(statusCode/  100 == 2) {
                    HttpEntity respEnt = response.getEntity();
                    String charset = EntityUtils.getContentCharSet(respEnt);
                    String jsonStr = EntityUtils.toString(respEnt, charset);
                    if(!jsonStr.isEmpty()) {
                        Gson gson = new GsonBuilder().create();
                        Type listType = new TypeToken<ArrayList<RndBind>>(){}.getType();
                        ArrayList bindings = gson.fromJson(jsonStr, listType);
                        return bindings;
                    }
                }
            }
        } catch(Exception ex) {
            logger.error("", ex);
        }
        return null;
    }
    public static RndCam createCam(String token, Config config, Location loc) throws ResponseException, IOException {
        RndCam cam = new RndCam();
        cam.name = String.format("%s-%s@%d", loc.ws.name, loc.site.name, loc.cam.cam_id);
        cam.project_id = config.upload.project_id;
        cam.type = "snapshot";
        cam.login = "";
        cam.password = "";
        cam.is_external = false;
        cam.source = "http://localhost/image.jpg";
        cam = createCam(config.upload.host_ctrl, config.upload.project_id, token, cam);
        bindCam(token, config, loc.cam.cam_id);
        return cam;
    }
    public static RndCam createCam(String host, int projectId, String token, RndCam cam) throws ResponseException, IOException {
        try(CloseableHttpClient client = HttpClients.createDefault()) {
            HttpPost req = new HttpPost(String.format("http://%s/projects/%d/cameras", host, projectId));
            req.addHeader("Authorization", String.format("Bearer %s", token));
            Gson gson = new GsonBuilder().create();
            String json = gson.toJson(cam);
            StringEntity entity = new StringEntity(json, "UTF-8");
            entity.setContentType("application/json");
            req.setEntity(entity);
            try(CloseableHttpResponse response = (CloseableHttpResponse) client.execute(req)) {
                Header[] headers = response.getAllHeaders();
                StatusLine statusLine = response.getStatusLine();
                final int statusCode = response.getStatusLine().getStatusCode();
                HttpEntity respEnt = response.getEntity();
                String charset = EntityUtils.getContentCharSet(respEnt);
                String respStr = EntityUtils.toString(respEnt, charset);
                if(statusCode/  100 == 2) {
                    Type type = new TypeToken<RndCam>(){}.getType();
                    cam = gson.fromJson(respStr, type);
                    return cam;
                }
                throw new ResponseException(statusCode);
            }
        }
    }
    public static RndCam updateCam(String host, int projectId, String token, RndCam cam) {
        try(CloseableHttpClient client = HttpClients.createDefault()) {
            HttpPut req = new HttpPut(String.format("http://%s/projects/%d/cameras/%d", host, projectId, cam.id));
            req.addHeader("Authorization", String.format("Bearer %s", token));
            Gson gson = new GsonBuilder().create();
            String json = gson.toJson(cam);
            StringEntity entity = new StringEntity(json, "UTF-8");
            entity.setContentType("application/json");
            req.setEntity(entity);
            try(CloseableHttpResponse response = (CloseableHttpResponse) client.execute(req)) {
                Header[] headers = response.getAllHeaders();
                StatusLine statusLine = response.getStatusLine();
                final int statusCode = response.getStatusLine().getStatusCode();
                if(statusCode/  100 == 2) {
                    HttpEntity respEnt = response.getEntity();
                    String charset = EntityUtils.getContentCharSet(respEnt);
                    String jsonStr = EntityUtils.toString(respEnt, charset);
                    if(!jsonStr.isEmpty()) {
                        Type type = new TypeToken<RndCam>(){}.getType();
                        cam = gson.fromJson(jsonStr, type);
                        return cam;
                    }
                }
            }
        } catch(Exception ex) {
            logger.error("", ex);
        }
        return null;
    }
    public static void bindCam(String token, Config config, int cam_id) {
        RndBind bind = new RndBind();
        bind.camera_id = cam_id;
        bind.scenario_id = config.upload.scenario_id;
        bindCam(config.upload.host_ctrl, config.upload.project_id, token, bind);
    }
    public static void bindCam(String host, int projectId, String token, RndBind bind) {
        try(CloseableHttpClient client = HttpClients.createDefault()) {
            HttpPost req = new HttpPost(String.format("http://%s/projects/%d/camera_bindings", host, projectId));
            req.addHeader("Authorization", String.format("Bearer %s", token));
            Gson gson = new GsonBuilder().create();
            String json = gson.toJson(bind);
            StringEntity entity = new StringEntity(json, "UTF-8");
            entity.setContentType("application/json");
            req.setEntity(entity);
            try(CloseableHttpResponse response = (CloseableHttpResponse) client.execute(req)) {
                Header[] headers = response.getAllHeaders();
                StatusLine statusLine = response.getStatusLine();
                final int statusCode = response.getStatusLine().getStatusCode();
                if(statusCode/  100 == 2) {
                    HttpEntity respEnt = response.getEntity();
                    String charset = EntityUtils.getContentCharSet(respEnt);
                    String jsonStr = EntityUtils.toString(respEnt, charset);
                    return;
                }
            }
        } catch(Exception ex) {
            logger.error("", ex);
        }
    }
    public static void deleteCam(String host, int projectId, String token, RndCam cam) {
        deleteCam(host, projectId, token, cam.id);
    }
    public static void deleteCam(String host, int projectId, String token, int id) {
        try(CloseableHttpClient client = HttpClients.createDefault()) {
            HttpDelete req = new HttpDelete(String.format("http://%s/projects/%d/cameras/%d", host, projectId, id));
            req.addHeader("Authorization", String.format("Bearer %s", token));
            try(CloseableHttpResponse response = (CloseableHttpResponse) client.execute(req)) {
                Header[] headers = response.getAllHeaders();
                StatusLine statusLine = response.getStatusLine();
                final int statusCode = response.getStatusLine().getStatusCode();
                if(statusCode/  100 == 2)
                    return;
                throw new ResponseException();
            }
        } catch(Exception ex) {
            logger.error("", ex);
        }
    }
    public static void deleteAllCams(Config config) throws SQLException, IOException, ResponseException {
        String token = getToken(config.upload.host_ctrl, config.upload.login, config.upload.password);
        ArrayList<RndCam> rndCams = getCamList(config.upload.host, config.upload.project_id, token);
        for(RndCam cam : rndCams) {
            deleteCam(config.upload.host_ctrl, config.upload.project_id, token, cam);
        }
    }
    public static void updateCamBinding(Connection conn, int cam_id,  int va_id) throws SQLException {
        String sql = "update cams set va_id=? where cam_id=?";
        try(PreparedStatement stm2 = conn.prepareStatement(sql)) {
            int nf = 0;
            stm2.setInt(++nf, va_id);
            stm2.setInt(++nf, cam_id);
            stm2.execute();
        }
    }
    public static void createCams(Config config) throws SQLException, IOException, ResponseException {
        String token = getToken(config.upload.host_ctrl, config.upload.login, config.upload.password);
        createCams(token, config);
    }
    public static void createCams(String token, Config config) throws SQLException, IOException, ResponseException {
        ArrayList<RndCam> rndCams = getCamList(config.upload.host_ctrl, config.upload.project_id, token);
        ArrayList<RndBind> rndBinds = getBindings(config.upload.host_ctrl, config.upload.project_id, token);
        logger.info("Got cams: {}, bindings: {}", rndCams.size(), rndBinds.size());
        String sql = "select * from cams";
        int existingCamCount = 0;
        int newCamCount = 0;
        try(Connection conn = DataBase.getConn()) {
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                ResultSet rs = stm.executeQuery();
                while(rs.next()) {
                    int cam_id = rs.getInt("cam_id");
                    int va_id = rs.getInt("va_id");
                    boolean found = false;
                    boolean bound = false;
                    RndCam cam = null;
                    if(va_id != 0) {
                        for(RndCam rndCam : rndCams) {
                            if(rndCam.id == va_id) {
                                found = true;
                                cam = rndCam;
                                for(RndBind bind : rndBinds) {
                                    if(bind.camera_id == va_id && bind.scenario_id == config.upload.scenario_id) {
                                        bound = true;
                                        ++existingCamCount;
                                        break;
                                    }
                                }
                                break;
                            }
                        }
                    }
                    if(!found) {
                        Location loc = TheApp.getLocationByCamId(config, cam_id);
                        if(loc != null) {
                            cam = new RndCam();
                            cam.name = String.format("%s-%s@%d", loc.ws.name, loc.site.name, cam_id);
                            cam.project_id = config.upload.project_id;
                            cam.type = "snapshot";
                            cam.login = "";
                            cam.password = "";
                            cam.is_external = false;
                            cam.source = "http://localhost/image.jpg";
                            cam = createCam(config.upload.host_ctrl, config.upload.project_id, token, cam);
                            if(cam != null) {
                                ++newCamCount;
                                updateCamBinding(conn, cam_id, cam.id);
                            }
                        }
                    }
                    if(!bound) {
                        bindCam(token, config, cam.id);
                    }
                }
            }
        }
        logger.info("Existing cams: {}, New cams: {}", existingCamCount, newCamCount);
    }
}
