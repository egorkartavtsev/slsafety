package slsafety.api;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import slsafety.api.info.Info;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.security.InvalidParameterException;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Iterator;
import java.util.TimeZone;
import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import javax.xml.bind.JAXBException;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.time.FastDateFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.app.TheApp;
public class ApiUploadServlet extends HttpServlet {
    static final Logger logger = LoggerFactory.getLogger("UPLOAD");
    protected final static boolean LOG_ENABLED = true;
    protected boolean sendok = false;
    FastDateFormat fdf = FastDateFormat.getInstance("yy-MM-dd-HH-mm-ss", TimeZone.getTimeZone("UTC"));
    FastDateFormat dirDateFormat = FastDateFormat.getInstance("yyyy/MM/dd/", TimeZone.getTimeZone("UTC"));
    byte[] image = null;
    public static void mylog(HttpServletRequest request, String msg) {
        if(!LOG_ENABLED)
            return;
        String addr = request.getRemoteAddr();
        logger.info("{} {}", addr, msg);
    }
    public void init(ServletConfig config) throws ServletException {
        super.init(config);
    }
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, InvalidParameterException {
        String reqUrl = "";
        try {
            reqUrl = request.getRequestURL() + "?" + request.getQueryString();
            EventData data = new EventData();
            data.guid = request.getParameter("id");
            failIf(data.guid == null, request, "id not found");
            Part part = request.getPart("info");
            failIf(part == null, request, "no info part");
            processInfoPart(request, data, part);
            part.delete();
            part = request.getPart("image");
            if(part != null) {
                processImagePart(request, data, part);
                part.delete();
            } else {
                logger.warn("no image part");
            }
            part = request.getPart("video");
            if(part != null) {
                processVideoPart(request, data, part);
                part.delete();
            }
            TheApp.getTheApp().addEvent(data, image);
        } catch(ServletException ex) {
            logger.error(ex.getMessage() + " - " + reqUrl);
            fail(request, "wrong format", true);
        } catch(IOException ex) {
            logger.error(ex.getMessage() + " - " + reqUrl);
            fail(request, "file upload exception", ex);
        } catch(IllegalStateException ex) {
            logger.error(ex.getMessage() + " - " + reqUrl);
            fail(request, "wrong data", true);
        } catch(Exception ex) {
            logger.error(ex.getMessage() + " - " + reqUrl);
            fail(request, "error", true);
        }
        sendOK(response);
    }
    protected void processInfoPart(HttpServletRequest request, EventData data, Part part) throws FileNotFoundException, IOException, JAXBException, SQLException {
        try(ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            try(InputStream is = part.getInputStream()) {
                IOUtils.copy(is, baos);
            }
            ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
            Info info = Info.load(bais);
            data.time = info.time_jpeg;
            data.cam_id = TheApp.getTheApp().getCamId(info);
            data.rcObj = info.rcObj;
            data.rcZone = info.rcZone;
            String dirName = TheApp.getTheApp().getDataPath() + dirDateFormat.format(data.time);
            File dir = new File(dirName);
            if(!dir.exists()) {
                failIf(!dir.mkdirs(), request, "can't create a folder: " + dirName);
            }
            data.guid = String.format("%d-%03d", data.time, data.cam_id);
            String fileName = String.format("%s/%s.xml", dirName, data.guid);
            bais.reset();
            try(FileOutputStream os = new FileOutputStream(fileName)) {
                IOUtils.copy(bais, os);
            }
        }
        part.delete();
    }
    protected void processImagePart(HttpServletRequest request, EventData data, Part part)
            throws SQLException, FileNotFoundException, IOException {
        failIf(part.getSize() >= 16 * 1024 * 1024, request, "image too large");
        if(part.getSize() == 0) {
            logger.error("zero size image");
            return;
        }
        String dirName = TheApp.getTheApp().getDataPath() + dirDateFormat.format(data.time);
        File dir = new File(dirName);
        if(!dir.exists()) {
            failIf(!dir.mkdirs(), request, "can't create a folder: " + dirName);
        }
        String fileName = String.format("%s/%d-%03d.jpg", dirName, data.time, data.cam_id);
        image = null;
        try(ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            try(InputStream is = part.getInputStream()) {
                IOUtils.copy(is, baos);
                image = baos.toByteArray();
            }
        }
        if(image != null) {
            try(FileOutputStream os = new FileOutputStream(fileName);
                InputStream is = new ByteArrayInputStream(image)) {
                IOUtils.copy(is, os);
            }
        }
    }
    protected void processVideoPart(HttpServletRequest request, EventData data, Part part)
            throws SQLException, FileNotFoundException, IOException {
        String dirName = TheApp.getTheApp().getDataPath() + dirDateFormat.format(data.time);
        File dir = new File(dirName);
        if(!dir.exists()) {
            failIf(!dir.mkdirs(), request, "can't create a folder: " + dirName);
        }
        String fileName = String.format("%s/%d-%03d.mp4", dirName, data.time, data.cam_id);
        try(FileOutputStream os = new FileOutputStream(fileName); InputStream is = part.getInputStream()) {
            IOUtils.copy(is, os);
        }
    }
    void sendOK(HttpServletResponse response) throws IOException {
        final String html =
                "<!DOCTYPE html>"
                + "<html><head><title>Upload OK</title></head>"
                + "<body>OK</body>"
                + "</html>";
        response.setContentType("text/html;charset=UTF-8");
        byte htmlBytes[] = html.getBytes("UTF-8");
        response.setContentLength(htmlBytes.length);
        try (OutputStream out = response.getOutputStream()) {
            out.write(htmlBytes);
            out.flush();
        }
    }
    void write(InputStream is, OutputStream os) throws IOException {
        byte buff[] = new byte[4096];
        for(;;) {
            int bytesRead = is.read(buff);
            if(bytesRead < 1)
                break;
            os.write(buff, 0, bytesRead);
        }
        os.flush();
    }
    void failIf(boolean err, HttpServletRequest request, String errorMsg) throws InvalidParameterException {
        if(err) {
            mylog(request, errorMsg);
            throw new InvalidParameterException(errorMsg);
        }
    }
    void failIf(boolean err, HttpServletRequest request, String errorMsg, boolean sendok) throws InvalidParameterException {
        if(err) {
            mylog(request, errorMsg);
            this.sendok = sendok;
            throw new InvalidParameterException(errorMsg);
        }
    }
    void fail(HttpServletRequest request, String errorMsg) throws InvalidParameterException {
        mylog(request, errorMsg);
        throw new InvalidParameterException(errorMsg);
    }
    void fail(HttpServletRequest request, String errorMsg, boolean sendok) throws InvalidParameterException {
        this.sendok = sendok;
        mylog(request, errorMsg);
        throw new InvalidParameterException(errorMsg);
    }
    void fail(HttpServletRequest request, String errorMsg, Exception ex) throws InvalidParameterException {
        mylog(request, errorMsg + " " + ex.toString());
        throw new InvalidParameterException(errorMsg);
    }
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            mylog(request, "GET");
        } catch(InvalidParameterException ex) {
            response.sendError(HttpURLConnection.HTTP_PRECON_FAILED, ex.getMessage());
        }
        response.sendError(HttpURLConnection.HTTP_BAD_METHOD);
    }
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            processRequest(request, response);
        } catch(InvalidParameterException ex) {
            if(sendok) {
                sendOK(response);
            } else {
                response.sendError(HttpURLConnection.HTTP_PRECON_FAILED, ex.getMessage());
            }
        }
    }
    @Override
    public String getServletInfo() {
        return "api for upload requests";
    }
    private Exception IllegalArgumentException() {
        throw new UnsupportedOperationException("Not supported yet.");
    }
    private Exception InvalidParameterException(String string) {
        throw new UnsupportedOperationException("Not supported yet.");
    }
    static class Rect {
        public int left;
        public int top;
        public int right;
        public int bottom;
        public Rect(int left, int top, int right, int bottom) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }
    };
}
