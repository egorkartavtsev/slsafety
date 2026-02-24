package slsafety.app.config;
import java.io.Serializable;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
public class Sites implements Serializable {
    private static final long serialVersionUID = 1L;
    static Logger logger = LoggerFactory.getLogger(Sites.class);
    public ArrayList<Site> sites = new ArrayList<>();
    public static int maxId = 0;
    synchronized public void get(JSONArray jsites) {
        for (int n = 0; n < jsites.length(); ++n) {
            try {
                JSONObject jsite = jsites.getJSONObject(n);
                Site site = new Site();
                site.get(jsite);
                sites.add(site);
                maxId = Math.max(maxId, site.id);
            } catch (Exception ex) {
                logger.debug("invalid site item");
            }
        }
    }
    synchronized public static Site getNew() {
        return new Site(++maxId);
    }
    synchronized public static int getNextId() {
        return ++maxId;
    }
    synchronized public Site addNew() {
        Site site = new Site(++maxId);
        sites.add(site);
        return site;
    }
    synchronized public Site addNew(String name) {
        Site site = new Site(++maxId, name);
        sites.add(site);
        return site;
    }
    synchronized public Site addNew(Site site) {
        site.id = ++maxId;
        sites.add(site);
        return site;
    }
    public void put(JSONArray jsites) {
        for (Site site : sites) {
            JSONObject jsite = new JSONObject();
            site.put(jsite);
            jsites.put(jsite);
        }
    }
    public Site getById(int id) {
        for (Site site : sites) {
            if (site.id == id) {
                return site;
            }
        }
        return null;
    }
    public void setById(int id, Site newSite) {
        for (int n = 0; n < sites.size(); ++n) {
            if (sites.get(n).id == id) {
                sites.set(n, newSite);
                break;
            }
        }
    }
}
