package slsafety.api.info;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.text.ParseException;
import java.util.TimeZone;
import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Unmarshaller;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlTransient;
import org.apache.commons.lang3.time.FastDateFormat;
@XmlRootElement(name="info")
public class Info implements Serializable {
    private static final long serialVersionUID = 1L;
    public String panel;
    public int level;
    public int export;
    public String camera;
    public String moniker;
    public String monikerhash;
    public String algo;
    public String importance;
    public String first;
    public String last;
    public String time;
    public String rect;
    public String zonerect;
    @XmlTransient
    public long time_first;
    @XmlTransient
    public long time_last;
    @XmlTransient
    public long time_jpeg;
    @XmlTransient
    public Rect rcObj;
    @XmlTransient
    public Rect rcZone;
    public static Info load(InputStream is) throws JAXBException {
        JAXBContext ctx = JAXBContext.newInstance(Info.class);
        Unmarshaller unmarshaller = ctx.createUnmarshaller();
        return (Info)unmarshaller.unmarshal(is);
    }
    Rect getRect(String rect) {
        String[] parts = rect.split(",");
        if(parts.length == 4) {
            Rect rc = new Rect();
            try {
                rc.x = Integer.parseInt(parts[0]);
                rc.y = Integer.parseInt(parts[1]);
                rc.width = Integer.parseInt(parts[2]) - rc.x;
                rc.height = Integer.parseInt(parts[3]) - rc.y;
                return rc;
            } catch(NumberFormatException ex) {
            }
        }
        return null;
    }
    void afterUnmarshal(Unmarshaller u, Object parent) throws ParseException {
        FastDateFormat fdf = FastDateFormat.getInstance("yy-MM-dd-hh-mm-ss", TimeZone.getTimeZone("UTC"));
        if(first != null)
            time_first = fdf.parse(first).getTime();
        if(last != null)
            time_last = fdf.parse(last).getTime();
        if(time != null)
            time_jpeg = fdf.parse(time).getTime();
        if(rect != null)
            rcObj = getRect(rect);
        if(zonerect != null)
            rcZone = getRect(zonerect);
    }
}
