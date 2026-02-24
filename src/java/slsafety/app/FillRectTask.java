package slsafety.app;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import javax.xml.bind.JAXBException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.api.info.Info;
import slsafety.sql.DataBase;
import static slsafety.web.list.ListPage.dirDateFormat;
public class FillRectTask implements Runnable {
    public static final Logger logger = LoggerFactory.getLogger(FillRectTask.class);
    String dataPath;
    @Override
    public void run() {
        dataPath = TheApp.getTheApp().getDataPath();
        try(Connection conn = DataBase.getConn()) {
            String sql = "SELECT * FROM events WHERE x IS NULL";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                ResultSet rs = stm.executeQuery();
                while(rs.next()) {
                    long event_id = rs.getLong("event_id");
                    long time = rs.getLong("time");
                    int cam_id = rs.getInt("cam_id");
                    fillRect(conn, event_id, time, cam_id);
                }
            }
        } catch (SQLException ex) {
            logger.error("", ex);
        }
    }
    void fillRect(Connection conn, long event_id, long time, int cam_id) {
        String guid = String.format("%d-%03d", time, cam_id);
        String dirName = dataPath + dirDateFormat.format(time);
        String pathName = String.format("%s/%s.xml", dirName, guid);
        String sql = "UPDATE events SET x=?, y=?, w=?, h=? WHERE event_id=?";
        try(FileInputStream fis = new FileInputStream(pathName)) {
            Info info = Info.load(fis);
            if(info.rcObj != null) {
                try(PreparedStatement stm = conn.prepareStatement(sql)) {
                    int nf = 0;
                    stm.setInt(++nf, info.rcObj.x);
                    stm.setInt(++nf, info.rcObj.y);
                    stm.setInt(++nf, info.rcObj.width);
                    stm.setInt(++nf, info.rcObj.height);
                    stm.setLong(++nf, event_id);
                    stm.execute();
                }
            }
        } catch (SQLException | JAXBException | IOException ex) {
            logger.error("", ex);
        }
    }
}
