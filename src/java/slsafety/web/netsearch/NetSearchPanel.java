package slgates.web.netsearch;
import java.io.FileInputStream;
import java.io.Serializable;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Base64;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Session;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.attributes.AjaxRequestAttributes;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.markup.repeater.RepeatingView;
import org.apache.wicket.markup.html.list.AbstractItem;
import org.apache.wicket.request.IRequestParameters;
import org.apache.wicket.util.string.StringValue;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
public class NetSearchPanel extends Panel {
    static final String clsidVideoServer = "{0B3EF77D-295D-11D8-823E-0008C7B3416D}";
    static final String clsidMultimediaServer = "{0B3EF791-295D-11D8-823E-0008C7B3416D}";
    static final String SESSION_CAMLIST = "nsdCamList";
    AbstractItem camList;
    RepeatingView camListView;
    public static class Cam implements Serializable {
        public String address;
        public String user;
        public String pass;
        public String name;
        public String mkHash;
    }
    static ArrayList<Cam> getCamList(String address, String user, String pass) {
        try {
            ArrayList<Cam> cams = new ArrayList<>();
            URL url = new URL(String.format("http://%s/enum/all", address));
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            if (!user.isEmpty() || !pass.isEmpty()) {
                String userpass = user.toString() + ":" + pass.toString();
                String basicAuth = "Basic " + new String(Base64.getEncoder().encode(userpass.getBytes()));
                conn.setRequestProperty("Authorization", basicAuth);
            }
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setValidating(true);
            factory.setIgnoringElementContentWhitespace(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(conn.getInputStream());
            XPath xPath = XPathFactory.newInstance().newXPath();
            NodeList servers = (NodeList) xPath.compile("/host/servers/server").evaluate(
                    doc, XPathConstants.NODESET);
            for (int n = 0; n < servers.getLength(); ++n) {
                String clsid = (String) xPath.evaluate("./clsid", servers.item(n), XPathConstants.STRING);
                if (clsidVideoServer.equals(clsid) || clsidMultimediaServer.equals(clsid)) {
                    String serverDescription = (String) xPath.evaluate("./description", servers.item(n), XPathConstants.STRING);
                    NodeList children = (NodeList) xPath.compile("./children/child").evaluate(
                            servers.item(n), XPathConstants.NODESET);
                    for (int c = 0; c < children.getLength(); ++c) {
                        String childDescription = (String) xPath.evaluate("./description", children.item(c), XPathConstants.STRING);
                        NodeList grandChildren = (NodeList) xPath.compile("./grandchildren/grandchild").evaluate(
                                children.item(c), XPathConstants.NODESET);
                        for (int gc = 0; gc < grandChildren.getLength(); ++gc) {
                            String grandchildDescription = (String) xPath.evaluate("./description", grandChildren.item(gc), XPathConstants.STRING);
                            String type = (String) xPath.evaluate("./type", grandChildren.item(gc), XPathConstants.STRING);
                            if ("video".equals(type)) {
                                String mk = (String) xPath.evaluate("./moniker", grandChildren.item(gc), XPathConstants.STRING);
                                String mk_hash = (String) xPath.evaluate("./moniker_hash", grandChildren.item(gc), XPathConstants.STRING);
                                Cam cam = new Cam();
                                cam.address = address;
                                cam.user = user;
                                cam.pass = pass;
                                cam.mkHash = mk_hash;
                                cam.name = String.format("%s@%s.%s",
                                        grandchildDescription,
                                        childDescription,
                                        serverDescription);
                                cams.add(cam);
                            }
                        }
                    }
                }
            }
            return cams;
        } catch (Exception ex) {
            return null;
        }
    }
    void fillCamList(ArrayList<Cam> cams, RepeatingView camListView) {
        for (Cam cam : cams) {
            AbstractItem item = new AbstractItem(camListView.newChildId());
            camListView.add(item);
            Label camLabel = new Label("nsdCamLabel", cam.name);
            item.add(new AttributeModifier("data-mkhash", cam.mkHash));
            item.add(new AttributeModifier("data-address", cam.address));
            item.add(new AttributeModifier("data-user", cam.user));
            item.add(new AttributeModifier("data-pass", cam.pass));
            item.add(new AttributeModifier("data-name", cam.name));
            item.add(new AttributeModifier("data-AbCd", "aBcD"));
            item.add(camLabel);
        }
    }
    public NetSearchPanel(String id) {
        super(id);
        camList = new AbstractItem("nsdCamList");
        camList.setOutputMarkupId(true);
        add(camList);
        camListView = new RepeatingView("nsdCam");
        camListView.setOutputMarkupId(true);
        Session session = Session.get();
        Object camsAttr = session.getAttribute(SESSION_CAMLIST);
        if (camsAttr != null) {
            ArrayList<Cam> cams = (ArrayList<Cam>) camsAttr;
            fillCamList(cams, camListView);
        }
        camList.add(camListView);
        AjaxLink nsdSearch = new AjaxLink("nsdSearch") {
            @Override
            public void onClick(AjaxRequestTarget art) {
                IRequestParameters params = getRequest().getRequestParameters();
                StringValue addressVal = params.getParameterValue("address");
                StringValue userVal = params.getParameterValue("user");
                StringValue passVal = params.getParameterValue("pass");
                String address = addressVal.toString();
                int pos = address.indexOf(":");
                if (pos < 0) {
                    address += ":3107";
                }
                ArrayList<Cam> cams = getCamList(address, userVal.toString(), passVal.toString());
                if (cams == null) {
                    art.appendJavaScript("alert('Не удалось получить список камер');");
                    return;
                }
                session.setAttribute(SESSION_CAMLIST, cams);
                camListView.removeAll();
                fillCamList(cams, camListView);
                art.add(camList);
                art.appendJavaScript("nsdOnNewList()");
            }
            @Override
            protected void updateAjaxAttributes(AjaxRequestAttributes attributes) {
                super.updateAjaxAttributes(attributes);
                attributes.getDynamicExtraParameters().add(
                        "return { address: $('#nsdAddress').val(), "
                        + "user: $('#nsdUser').val(),"
                        + "pass: $('#nsdPass').val() };"
                );
            }
        };
        add(nsdSearch);
    }
}
