package slsafety.app.config;
import java.io.Serializable;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONObject;
public class CamGroup implements Serializable {
    private static final long serialVersionUID = 1L;
	public int id;
	public String name;
	public ArrayList<Integer> cams;
	public CamGroup() {
		this.id = 0;
		cams = new ArrayList<>();
	}
	public CamGroup(int id) {
		this.id = id;
		cams = new ArrayList<>();
	}
	public void get(JSONObject jgroup) {
		id = jgroup.getInt("id");
		name = jgroup.getString("name");
		cams = new ArrayList<>();
		if(jgroup.has("cams")) {
			JSONArray jcams = jgroup.getJSONArray("cams");
			for(int nc = 0; nc < jcams.length(); ++nc) {
				cams.add(jcams.getInt(nc));
			}
		}
	}
	public void put(JSONObject jgroup) {
		jgroup.put("id", id);
		jgroup.put("name", name);
		JSONArray jcams = new JSONArray();
		for(int id : cams) {
			jcams.put(id);
		}
		jgroup.put("cams", jcams);
	}
}
