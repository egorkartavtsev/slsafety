package slsafety.app.config;
import java.io.Serializable;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
public class Workshops implements Serializable {
    private static final long serialVersionUID = 1L;
    static Logger logger = LoggerFactory.getLogger(Workshops.class);
    public ArrayList<Workshop> workshops = new ArrayList<>();
    public static int maxId = 0;
    synchronized public void get(JSONArray jworkshops) {
        for (int n = 0; n < jworkshops.length(); ++n) {
            try {
                JSONObject jworkshop = jworkshops.getJSONObject(n);
                Workshop workshop = new Workshop();
                workshop.get(jworkshop);
                workshops.add(workshop);
                maxId = Math.max(maxId, workshop.id);
            } catch (Exception ex) {
                logger.debug("invalid workshop item");
            }
        }
    }
    synchronized public static Workshop getNew() {
        return new Workshop(++maxId);
    }
    synchronized public static int getNextId() {
        return ++maxId;
    }
    synchronized public Workshop addNew() {
        Workshop workshop = new Workshop(++maxId);
        workshops.add(workshop);
        return workshop;
    }
    synchronized public Workshop addNew(String name) {
        Workshop workshop = new Workshop(++maxId, name);
        workshops.add(workshop);
        return workshop;
    }
    synchronized public Workshop addNew(Workshop workshop) {
        workshop.id = ++maxId;
        workshops.add(workshop);
        return workshop;
    }
    public void put(JSONArray jworkshops) {
        for (Workshop workshop : workshops) {
            JSONObject jworkshop = new JSONObject();
            workshop.put(jworkshop);
            jworkshops.put(jworkshop);
        }
    }
    public Workshop getById(int id) {
        for (Workshop workshop : workshops) {
            if (workshop.id == id) {
                return workshop;
            }
        }
        return null;
    }
    public void setById(int id, Workshop newWorkshop) {
        for (int n = 0; n < workshops.size(); ++n) {
            if (workshops.get(n).id == id) {
                workshops.set(n, newWorkshop);
                break;
            }
        }
    }
}
