package slsafety.api.info;
import java.io.Serializable;
import java.sql.ResultSet;
import java.sql.SQLException;
public class Rect implements Serializable {
    private static final long serialVersionUID = 1L;
    public int x;
    public int y;
    public int width;
    public int height;
    public Rect() {
    }
    public Rect(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.width = w;
        this.height = h;
    }
    public static Rect load(ResultSet rs, String pref) throws SQLException {
        if(pref == null)
            pref = "";
        boolean wasNull = false;
        Rect rc = new Rect();
        rc.x = rs.getInt(pref + "x");
        if(rs.wasNull())
            wasNull = true;
        rc.y = rs.getInt(pref + "y");
        if(rs.wasNull())
            wasNull = true;
        rc.width = rs.getInt(pref + "w");
        if(rs.wasNull())
            wasNull = true;
        rc.height = rs.getInt(pref + "h");
        if(rs.wasNull())
            wasNull = true;
        return wasNull ? null : rc;
    }
}
