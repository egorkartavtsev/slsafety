package slsafety.app.config;
import java.io.File;
import java.io.IOException;
import java.io.Serializable;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.apache.commons.io.FileUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
public class Config implements Serializable {
    private static final long serialVersionUID = 1L;
    static Logger logger = LoggerFactory.getLogger(Config.class);
    static String configFile;
    public Users users;
    public Cams cams;
    public Workshops workshops;
    public Params params;
    public Email email;
    public UploadConfig upload;
    static {
        if (new File("c:").exists()) {
            configFile = "c:/slsafety/slsafety.cfg";
        } else {
            configFile = "/opt/slsafety/slsafety.cfg";
        }
    }
    public Config() {
    }
    static String getConfigFile() {
        return configFile;
    }
    public static String get(JSONObject jo, String key, String defVal) {
        try {
            return jo.getString(key);
        } catch (Exception ex) {
            return defVal;
        }
    }
    public static Boolean get(JSONObject jo, String key, Boolean defVal) {
        try {
            return jo.getBoolean(key);
        } catch (Exception ex) {
            return defVal;
        }
    }
    public static int get(JSONObject jo, String key, int defVal) {
        try {
            return jo.getInt(key);
        } catch (Exception ex) {
            return defVal;
        }
    }
    public boolean load() {
        try {
            users = new Users();
            cams = new Cams();
            params = new Params();
            workshops = new Workshops();
            email = new Email();
            upload = new UploadConfig();
            byte[] content = Files.readAllBytes(Paths.get(configFile));
            int offset = 0;
            int length = content.length;
            if (length >= 3 && (content[0] & 0xFF) == 0x00EF
                    && (content[1] & 0xFF) == 0x00BB
                    && (content[2] & 0xFF) == 0x00BF) {
                offset += 3;
                length -= 3;
            }
            String json = new String(content, offset, length, Charset.forName("UTF-8"));
            JSONObject root = new JSONObject(json);
            if (root.has("cams")) {
                JSONArray jcams = root.getJSONArray("cams");
                cams.get(jcams);
            }
            if (root.has("workshops")) {
                JSONArray jworkshops = root.getJSONArray("workshops");
                workshops.get(jworkshops);
            }
            if(root.has("email")) {
                try {
                    JSONObject j = root.getJSONObject("email");
                    email.get(j);
                } catch (Exception ex) {
                    logger.debug("invalid Email item");
                }
            }
            if(root.has("upload")) {
                try {
                    JSONObject j = root.getJSONObject("upload");
                    upload.get(j);
                    if(upload.host_ctrl == null || upload.host_ctrl.isEmpty()) {
                        if(upload.host != null && !upload.host.isEmpty()) {
                            String s[] = upload.host.split(":");
                            if(s.length == 1) {
                                upload.host_ctrl = upload.host + ":80";
                                upload.host = upload.host + ":8081";
                            } else {
                                upload.host_ctrl = s[0] + ":80";
                            }
                        }
                    }
                } catch (Exception ex) {
                    logger.debug("invalid Upload item");
                }
            }
            if (root.has("users")) {
                JSONArray jusers = root.getJSONArray("users");
                users.get(jusers);
            }
            if (root.has("params")) {
                try {
                    JSONObject jparams = root.getJSONObject("params");
                    params.get(jparams);
                } catch (Exception ex) {
                    logger.debug("invalid Params item");
                }
            }
        } catch (IOException ex) {
            logger.error("", ex);
            return false;
        }
        return true;
    }
    public boolean save() {
        try {
            JSONObject root = new JSONObject();
            JSONArray jusers = new JSONArray();
            users.put(jusers);
            root.put("users", jusers);
            JSONArray jworkshops = new JSONArray();
            workshops.put(jworkshops);
            root.put("workshops", jworkshops);
            JSONArray jcams = new JSONArray();
            cams.put(jcams);
            root.put("cams", jcams);
            JSONObject jparams = new JSONObject();
            params.put(jparams);
            root.put("params", jparams);
            JSONObject jemail = new JSONObject();
            email.put(jemail);
            root.put("email", jemail);
            JSONObject jupload = new JSONObject();
            upload.put(jupload);
            root.put("upload", jupload);
            String json = root.toString(2);
            byte[] content = json.getBytes(Charset.forName("UTF-8"));
            FileUtils.writeByteArrayToFile(new File(configFile), content);
            return true;
        } catch (Exception ex) {
            logger.error("Can't save config", ex);
            return false;
        }
    }
}
