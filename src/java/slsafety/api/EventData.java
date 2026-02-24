package slsafety.api;
import java.io.File;
import java.io.Serializable;
import java.sql.ResultSet;
import java.sql.SQLException;
import slsafety.api.info.Rect;
public class EventData implements Serializable {
    public long event_id = 0;
    public String guid;
    public int cam_id;
    public long time;
    public int mark;
    public int reaction_id;
    public String reaction_name;
    public Rect rcObj;
    public Rect rcZone;
    public static EventData load(File f)  {
        EventData data = new EventData();
        data.guid = f.getName();
        int pos = data.guid.lastIndexOf(".");
        if(pos >= 0)
            data.guid = data.guid.substring(0, pos);
        String[] parts = data.guid.split("-");
        data.time = Long.parseLong(parts[0]);
        data.cam_id = Integer.parseInt(parts[1]);
        return data;
    }
    public EventData load(ResultSet rs) throws SQLException {
        event_id = rs.getLong("event_id");
        cam_id = rs.getInt("cam_id");
        time = rs.getLong("time");
        rcObj = Rect.load(rs, null);
        rcZone = Rect.load(rs, "z_");
        mark = rs.getInt("mark");
        guid = String.format("%d-%03d", time, cam_id);
        reaction_id = rs.getInt("reaction_id");
        reaction_name = rs.getString("name");
        return this;
    }
}
