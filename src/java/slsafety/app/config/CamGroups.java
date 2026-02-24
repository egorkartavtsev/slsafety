package slsafety.app.config;
import java.io.Serializable;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONObject;
import static slsafety.app.config.Config.logger;
public class CamGroups implements Serializable {
    private static final long serialVersionUID = 1L;
    public ArrayList<CamGroup> groups = new ArrayList<>();
    public static int maxId = 0;
    synchronized public void get(JSONArray jgroups) {
        for (int n = 0; n < jgroups.length(); ++n) {
            try {
                JSONObject jgroup = jgroups.getJSONObject(n);
                CamGroup group = new CamGroup();
                group.get(jgroup);
                groups.add(group);
                maxId = Math.max(maxId, group.id);
            } catch (Exception ex) {
                logger.debug("invalid CamGroup item");
            }
        }
    }
    synchronized public static CamGroup getNew() {
        return new CamGroup(++maxId);
    }
    synchronized public CamGroup addNew() {
        CamGroup group = new CamGroup(++maxId);
        groups.add(group);
        return group;
    }
    public void put(JSONArray jgroups) {
        for (CamGroup group : groups) {
            JSONObject jgroup = new JSONObject();
            group.put(jgroup);
            jgroups.put(jgroup);
        }
    }
    public CamGroup getById(int id) {
        for (CamGroup group : groups) {
            if (group.id == id) {
                return group;
            }
        }
        return null;
    }
    public void setById(int id, CamGroup newGroup) {
        for (int n = 0; n < groups.size(); ++n) {
            if (groups.get(n).id == id) {
                groups.set(n, newGroup);
                break;
            }
        }
    }
}
