package slsafety.app.config;
import java.io.Serializable;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONObject;
import static slsafety.app.config.Config.logger;
public class Cams implements Serializable {
    private static final long serialVersionUID = 1L;
    public ArrayList<Cam> cams = new ArrayList<>();
    public static int maxId = 0;
    synchronized public void get(JSONArray jcams) {
        for (int n = 0; n < jcams.length(); ++n) {
            try {
                JSONObject jcam = jcams.getJSONObject(n);
                Cam cam = new Cam();
                cam.get(jcam);
                cams.add(cam);
                maxId = Math.max(maxId, cam.cam_id);
            } catch (Exception ex) {
                logger.debug("invalid Cam item");
            }
        }
    }
    synchronized public static Cam getNew() {
        return new Cam(++maxId);
    }
    synchronized public static int getNextId() {
        return ++maxId;
    }
    synchronized public Cam addNew() {
        Cam cam = new Cam(++maxId);
        cams.add(cam);
        return cam;
    }
    synchronized public Cam addNew(Cam cam) {
        cam.cam_id = ++maxId;
        cams.add(cam);
        return cam;
    }
    synchronized public Cam addCam(Cam cam) {
        maxId = Math.max(maxId, cam.cam_id);
        cams.add(cam);
        return cam;
    }
    public void put(JSONArray jcams) {
        for (Cam cam : cams) {
            JSONObject jcam = new JSONObject();
            cam.put(jcam);
            jcams.put(jcam);
        }
    }
    public Cam getById(int id) {
        for (Cam cam : cams) {
            if (cam.cam_id == id) {
                return cam;
            }
        }
        return null;
    }
    public void setById(int id, Cam newCam) {
        for (int n = 0; n < cams.size(); ++n) {
            if (cams.get(n).cam_id == id) {
                cams.set(n, newCam);
                break;
            }
        }
    }
}
