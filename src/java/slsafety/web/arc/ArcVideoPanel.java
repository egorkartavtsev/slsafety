package slsafety.web.arc;
import gc.Camera;
import gc.Server;
import gc.User;
import gc.util.HttpUtils;
import gc.util.ImageUtils;
import gc.util.MultipartReader;
import gc.video.Sample;
import java.awt.Dimension;
import java.awt.geom.AffineTransform;
import java.awt.image.AffineTransformOp;
import org.apache.wicket.markup.html.image.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.net.HttpCookie;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpression;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.io.IOUtils;
import org.apache.wicket.Component;
import org.apache.wicket.ajax.AbstractDefaultAjaxBehavior;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.request.resource.AbstractResource;
import org.apache.wicket.request.resource.IResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
public class ArcVideoPanel extends Panel {
    public static final Logger logger = LoggerFactory.getLogger(ArcVideoPanel.class);
    User user;
    Camera cam;
    ArcCam[] cams;
    int imageWidth = 0;
    int imageHeight = 0;
    long lastSampleTime;
    String id;
    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    int error = 0;
    HashMap<String, String> cookies = new HashMap<>();
    static final String COOKIES_HEADER = "Set-Cookie";
    boolean arcResize = true;
    boolean arcFlip = true;
    public static String findCam(Document doc, String camMk, boolean needStandby) throws XPathExpressionException {
        XPathFactory pathFactory = XPathFactory.newInstance();
        XPath xpath = pathFactory.newXPath();
        XPathExpression expr = xpath.compile(String.format("//moniker_hash[text()='%s']", camMk));
        NodeList nodes = (NodeList) expr.evaluate(doc, XPathConstants.NODESET);
        if (nodes.getLength() != 1) {
            logger.debug("no moniker_hash for {}", camMk);
            return null;
        }
        String mk = ((Element) nodes.item(0).getParentNode()).getElementsByTagName("moniker").item(0).getTextContent();
        int pos = mk.indexOf("~ItemMoniker");
        if (pos < 0) {
            logger.debug("no ~ItemMoniker for {}", camMk );
            return null;
        }
        mk = mk.substring(pos).replace("~", "&");
        expr = xpath.compile(String.format(
                "//grandchild/moniker[contains(text(), '%s')]", mk));
        nodes = (NodeList) expr.evaluate(doc, XPathConstants.NODESET);
        int len = nodes.getLength();
        if (nodes.getLength() < 1) {
            logger.debug("no grandchild/moniker for {}", camMk);
            return null;
        }
        expr = xpath.compile("../moniker_hash");
        mk = null;
        for(int c = 0; c < nodes.getLength(); ++c) {
            NodeList nodesMk = (NodeList) expr.evaluate(nodes.item(c), XPathConstants.NODESET);
            if(nodesMk.getLength() != 1) {
                logger.debug("no moniker for {}", camMk);
                continue;
            }
            String txt = nodes.item(c).getTextContent();
            boolean isStandby = txt.contains("-StandbyRecord");
            if(needStandby) {
                if(isStandby) {
                    mk = nodesMk.item(0).getTextContent();
                    break;
                }
            } else {
                if(!isStandby) {
                    mk = nodesMk.item(0).getTextContent();
                    break;
                }
            }
        }
        logger.debug("camMk: {}, arcMk: {}", camMk, mk);
        return mk;
    }
    public static String findCamInArc(String server, int port, String camMk, String userName, String userPass, boolean needStandby)
            throws MalformedURLException, IOException, SAXException, XPathExpressionException, ParserConfigurationException {
        String baseUrl = "http://%s:%s/enum/all";
        String urlstr = String.format(baseUrl, server, port);
        URL url = new URL(urlstr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        String authString = getBasicAuthStr(userName, userPass);
        if(authString != null)
            conn.setRequestProperty("Authorization", authString);
        int code = conn.getResponseCode();
        if (code != 200) {
            logger.debug("get enum failed. url: {}, code: {}", urlstr, code);
            return null;
        }
        DocumentBuilder docBuilder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        Document doc = docBuilder.parse(conn.getInputStream());
        return findCam(doc, camMk, needStandby);
    }
    public static String[] findCamsInArc(ArcCam[] cams, boolean needStandby) throws MalformedURLException, IOException, SAXException, XPathExpressionException, ParserConfigurationException {
        String baseUrl = "http://%s:%s/enum/all";
        String[] arcMks = new String[cams.length];
        String prevUrlStr = "";
        String prevAuthStr = "";
        Document doc = null;
        for (int n = 0; n < cams.length; ++n) {
            ArcCam cam = cams[n];
            Server server = cam.cam.getServer();
            User user = cam.user;
            String urlStr = String.format(baseUrl, server.getHost(), server.getPort());
            String authStr = getBasicAuthStr(user);
            if (!urlStr.equals(prevUrlStr) || !authStr.equals(prevAuthStr)) {
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                if(authStr != null)
                    conn.setRequestProperty("Authorization", authStr);
                int code = conn.getResponseCode();
                if (code != 200) {
                    logger.debug("get enum failed. url: {}, code: {}", urlStr, code);
                    continue;
                }
                DocumentBuilder docBuilder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
                String xml = IOUtils.toString(conn.getInputStream(), "UTF-8");
                doc = docBuilder.parse(new InputSource(new StringReader(xml)));
                prevUrlStr = urlStr;
                prevAuthStr = authStr;
            }
            String mk = findCam(doc, cam.cam.getHash(), needStandby);
            arcMks[n] = mk;
        }
        return arcMks;
    }
    byte[] flip(byte[] data) {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(data)) {
            BufferedImage image = ImageIO.read(bais);
            AffineTransform tx = AffineTransform.getScaleInstance(1, -1);
            tx.translate(0, -image.getHeight(null));
            AffineTransformOp op = new AffineTransformOp(tx, AffineTransformOp.TYPE_NEAREST_NEIGHBOR);
            image = op.filter(image, null);
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                ImageIO.write(image, "jpg", baos);
                return baos.toByteArray();
            }
        } catch (Exception ex) {
        }
        return data;
    }
    void getCookies(HttpURLConnection conn) {
        Map<String, List<String>> headerFields = conn.getHeaderFields();
        List<String> cookiesHeader = headerFields.get(COOKIES_HEADER);
        if (cookiesHeader != null) {
            for (String cookie : cookiesHeader) {
                HttpCookie c = HttpCookie.parse(cookie).get(0);
                cookies.put(c.getName(), c.toString());
            }
        }
    }
    void setCookies(HttpURLConnection conn) {
        if (!cookies.isEmpty()) {
            String s = String.join(";", cookies.values());
            conn.setRequestProperty("Cookie", s);
        }
    }
    public byte[] getGCSample(int cam, long startTime, int skip, int width, int height) throws MalformedURLException, IOException {
        long curTime = System.currentTimeMillis();
        String baseUrl = "http://%s:%d/%s/video?jpeg&info&begin=%d&skip=%d";
        Date d = new Date(startTime);
        if (cam < 0 || cam >= cams.length) {
            logger.debug("wrong cam index: {} {}", cam, cams.length);
            return null;
        }
        ArcCam arcCam = cams[cam];
        if (arcCam == null) {
            return null;
        }
        String mk = arcCam.cam.getHash();
        String strurl = String.format(baseUrl,
                arcCam.cam.getServer().getHost(),
                arcCam.cam.getServer().getPort(),
                mk, startTime, skip);
        if (arcResize) {
            if (imageWidth != 0 && imageHeight != 0) {
                if (width != 0 && height != 0) {
                    int newHeight = width * imageHeight/  imageWidth;
                    if (newHeight < height) {
                        height = newHeight;
                    } else {
                        width = height * imageWidth/  imageHeight;
                    }
                    strurl += String.format("&resample=%dx%d", width, height);
                }
            }
        }
        URL url = new URL(strurl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        String authString = getBasicAuthStr(arcCam.user);
        if(authString != null)
            conn.setRequestProperty("Authorization", authString);
        setCookies(conn);
        int code = conn.getResponseCode();
        if (code != 200) {
            logger.debug("get url failed: url: {}, code: {}", strurl, code);
            return null;
        }
        getCookies(conn);
        boolean multipart = true;
        byte[] jpeg = null;
        if (multipart) {
            Sample lastSample = loadMultipart(conn);
            jpeg = lastSample.getImage();
            lastSampleTime = lastSample.getTime().getTime();
        } else {
            jpeg = IOUtils.toByteArray(conn.getInputStream());
        }
        conn.disconnect();
        long stop = System.currentTimeMillis();
        if (arcResize && arcFlip && imageWidth != 0) {
            jpeg = flip(jpeg);
        }
        if (imageWidth == 0 || imageHeight == 0) {
            getImageSize(jpeg);
        }
        return jpeg;
    }
    void getImageSize(byte[] data) {
        if (data != null) {
            try (ByteArrayInputStream bais = new ByteArrayInputStream(data)) {
                Dimension dim = ImageUtils.getImageSize(bais);
                imageWidth = dim.width;
                imageHeight = dim.height;
            } catch (Exception ex) {
            }
        }
    }
    Sample loadMultipart(HttpURLConnection conn) throws IOException {
        String contentType = conn.getContentType();
        if (contentType == null) {
            throw new IOException("No content type");
        }
        String boundary = null;
        for (Map.Entry<String, String> param : HttpUtils.getHeaderValueParameters(contentType).entrySet()) {
            if (param.getKey().equalsIgnoreCase("boundary")) {
                boundary = param.getValue();
                break;
            }
        }
        if (boundary == null) {
            throw new IOException("No boundary specified");
        }
        InputStream is = conn.getInputStream();
        MultipartReader.Entity e1 = MultipartReader.readEntity(is, boundary);
        MultipartReader.Entity e2 = MultipartReader.readEntity(is, boundary);
        byte[] jpeg = null;
        if (e1.getType().equalsIgnoreCase("text/xml")
                && e2.getType().equalsIgnoreCase("image/jpeg")) {
            return new Sample(e1.getBody(), e2.getBody());
        }
        return null;
    }
    static String getBasicAuthStr(User user) {
        return getBasicAuthStr(user.getLogin(), user.getPassword());
    }
    static String getBasicAuthStr(String userName, String userPass) {
        String authString = null;
        if(userName != null && !userName.isEmpty() &&
                userPass != null && !userPass.isEmpty()) {
            authString = userName + ":" + userPass;
            authString = "Basic " + new String(Base64.encodeBase64(authString.getBytes()));
        }
        return authString;
    }
    public long getGCInfo(String address, String mk, String userName, String userPass, long begin, int skip) throws MalformedURLException, IOException, SAXException, ParserConfigurationException {
        String baseUrl = "http://%s/%s/video?jpeg&begin=%d&skip=%d&info=only";
        Date d = new Date(begin);
        String strurl = String.format(baseUrl, address, mk, begin, skip);
        URL url = new URL(strurl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        String authString = getBasicAuthStr(userName, userPass);
        if(authString != null)
            conn.setRequestProperty("Authorization", authString);
        int code = conn.getResponseCode();
        if (code != 200) {
            logger.debug("get info failed: url: {}, code: {}", strurl, code);
            return 0;
        }
        DocumentBuilder docBuilder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        Document doc = docBuilder.parse(conn.getInputStream());
        conn.disconnect();
        Element root = doc.getDocumentElement();
        return Long.parseLong(root.getElementsByTagName("time").item(0).getTextContent());
    }
    private class ArcImageResource extends AbstractResource {
        @Override
        protected ResourceResponse newResourceResponse(Attributes attributes) {
            ResourceResponse resourceResponse = new AbstractResource.ResourceResponse();
            try {
                Integer width = attributes.getRequest().getRequestParameters().getParameterValue("width").toOptionalInteger();
                Integer height = attributes.getRequest().getRequestParameters().getParameterValue("height").toOptionalInteger();
                Long startTime = attributes.getRequest().getRequestParameters().getParameterValue("arc_rt").toOptionalLong();
                Integer skip = attributes.getRequest().getRequestParameters().getParameterValue("arc_skip").toOptionalInteger();
                Integer cam = attributes.getRequest().getRequestParameters().getParameterValue("arc_cam").toOptionalInteger();
                if (startTime != null) {
                    if (skip == null) {
                        skip = 0;
                    }
                    byte[] data = getGCSample(cam, startTime, skip, width, height);
                    resourceResponse.setContentType("image/jpg");
                    resourceResponse.setContentLength(data.length);
                    resourceResponse.disableCaching();
                    resourceResponse.setWriteCallback(new AbstractResource.WriteCallback() {
                        @Override
                        public void writeData(Attributes attributes) {
                            try {
                                attributes.getResponse().write(data);
                            } catch (Exception ex) {
                                logger.error("resonse write: {}", ex.getMessage());
                            }
                        }
                    });
                    return resourceResponse;
                }
            } catch (Exception e) {
                logger.error("resource response: {}", e.getMessage());
                ++error;
            }
            resourceResponse.setContentType("text/plain");
            resourceResponse.setContentLength(0);
            resourceResponse.disableCaching();
            resourceResponse.setWriteCallback(new AbstractResource.WriteCallback() {
                @Override
                public void writeData(Attributes attributes) {
                    attributes.getResponse().write("");
                }
            });
            return resourceResponse;
        }
    }
    public ArcVideoPanel(String id) {
        super(id);
        setOutputMarkupId(true);
        this.id = id;
    }
    @Override
    public void onInitialize() {
        super.onInitialize();
        IResource res = new ArcImageResource();
        add(new Image("arc-sample", res));
        cookies.clear();
        add(new AbstractDefaultAjaxBehavior() {
            @Override
            protected void respond(AjaxRequestTarget art) {
                art.appendJavaScript(
                    String.format(
                        "ArcVideoPanel.setImageTime(%d);", lastSampleTime));
            }
            @Override
            public void renderHead(Component component, IHeaderResponse response) {
                super.renderHead(component, response);
                String js = String.format(
                        "ArcVideoPanel.avpCB = '%s';",
                        getCallbackUrl().toString());
                response.render(JavaScriptHeaderItem.forScript(js, "cb-" + id));
            }
        });
    }
    public void start(final AjaxRequestTarget target) {
        int delay = 0;
        target.appendJavaScript("ArcVideoPanel.start('" + getMarkupId() + "'," + delay + ");");
    }
    public void stop(final AjaxRequestTarget target) {
        target.appendJavaScript("ArcVideoPanel.stop('" + getMarkupId() + "');");
    }
    public void setCamera(Camera cam) {
        this.cam = cam;
    }
    public void setCams(ArcCam[] cams) {
        this.cams = cams;
    }
    public void setUser(User user) {
        this.user = user;
    }
}
