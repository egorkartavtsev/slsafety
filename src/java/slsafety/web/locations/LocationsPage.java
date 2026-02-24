package slsafety.web.locations;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.ajax.AbstractDefaultAjaxBehavior;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.form.AjaxSubmitLink;
import org.apache.wicket.authroles.authorization.strategies.role.Roles;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.HiddenField;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.list.AbstractItem;
import org.apache.wicket.markup.repeater.RepeatingView;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.IRequestParameters;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.string.StringValue;
import org.apache.wicket.util.template.PackageTextTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.app.TheApp;
import slsafety.app.config.Cam;
import slsafety.app.config.Cams;
import slsafety.app.config.Location;
import slsafety.app.config.Site;
import slsafety.app.config.Workshop;
import slsafety.app.config.Workshops;
import slsafety.web.BasePage;
@AuthorizeInstantiation(Roles.ADMIN)
public class LocationsPage extends BasePage {
    public static final Logger logger = LoggerFactory.getLogger(LocationsPage.class);
    public LocationsPage(PageParameters params) {
        super(params);
        TheApp theApp = TheApp.getTheApp();
        getParams(params);
        HashMap<Integer, ArrayList<Cam>> camMap = new HashMap<>();
        for(Cam cam : theApp.config.cams.cams) {
            ArrayList<Cam> cams = camMap.get(cam.site_id);
            if(cams == null) {
                cams = new ArrayList<Cam>();
                camMap.put(cam.site_id, cams);
            }
            cams.add(cam);
        }
        RepeatingView view = new RepeatingView("row");
        add(view);
        fillList(view, camMap);
        Form camForm = new Form("camForm");
        add(camForm);
        HiddenField<Integer> siteIdField = new HiddenField<>("dlgSiteId", Model.of(0));
        camForm.add(siteIdField);
        camForm.add(new AjaxSubmitLink("camSubmit") {
            @Override
            protected void onSubmit(AjaxRequestTarget art, Form form) {
                IRequestParameters params = RequestCycle.get().getRequest().getRequestParameters();
                int siteId = siteIdField.getModelObject();
                StringValue c = params.getParameterValue("cams");
                int camId = c.toInt();
                for(Cam cam : TheApp.getTheApp().config.cams.cams) {
                    if(cam.cam_id == camId)
                        cam.site_id = siteId;
                }
                try {
                    TheApp.getTheApp().setCamSite(camId, siteId);
                } catch(SQLException ex) {
                    logger.error("", ex);
                }
                TheApp.getTheApp().config.save();
                setResponsePage(LocationsPage.class);
            }
        });
        view = new RepeatingView("camItem");
        camForm.add(view);
        fillCamList(view);
        add(new AbstractDefaultAjaxBehavior() {
            @Override
            protected void respond(AjaxRequestTarget target) {
                IRequestParameters params = RequestCycle.get().getRequest().getRequestParameters();
                StringValue c = params.getParameterValue("c");
                StringValue t = params.getParameterValue("t");
                StringValue i = params.getParameterValue("id");
                if (c != null && t != null && i != null) {
                    String cmd = c.toString();
                    String type = t.toString();
                    int id = i.toInt(0);
                    TheApp theApp = TheApp.getTheApp();
                    try {
                        if("d".equals(cmd)) {
                            if("c".equals(type)) {
                                for(Cam cam : theApp.config.cams.cams) {
                                    if(cam.cam_id == id) {
                                        theApp.setCamSite(cam.cam_id, 0);
                                        cam.site_id = 0;
                                        break;
                                    }
                                }
                            } else if("w".equals(type)) {
                                Iterator<Workshop> it = theApp.config.workshops.workshops.iterator();
                                while(it.hasNext()){
                                    if(it.next().id == id){
                                        removeCamsFromWS(id);
                                        it.remove();
                                        break;
                                    }
                                }
                            } else if("s".equals(type)) {
                                for(Workshop ws : theApp.config.workshops.workshops) {
                                    Iterator<Site> it = ws.sites.sites.iterator();
                                    while(it.hasNext()){
                                        if(it.next().id == id){
                                            removeCamsFromSite(id);
                                            it.remove();
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                    } catch(SQLException ex) {
                        logger.error("", ex);
                        target.appendJavaScript("; alert('Error');");
                    }
                }
                TheApp.getTheApp().config.save();
                setResponsePage(LocationsPage.class);
            }
            @Override
            public void renderHead(Component component, IHeaderResponse response) {
                super.renderHead(component, response);
                Map<String, Object> map = new HashMap<>();
                map.put("callbackUrl", getCallbackUrl().toString());
                String js = new PackageTextTemplate(this.getClass(), "ajax_loc.js").asString(map);
                response.render(JavaScriptHeaderItem.forScript(js, "ajax_loc"));
            }
        });
        Form form = new Form("addForm");
        add(form);
        HiddenField<Integer> idField = new HiddenField<>("dlgId", Model.of(0));
        HiddenField<Integer> parentIdField = new HiddenField<>("dlgParentId", Model.of(0));
        HiddenField<String> typeField = new HiddenField<>("dlgType", Model.of(""));
        TextField<String> nameField = new TextField<>("dlgName", Model.of(""));
        form.add(idField);
        form.add(parentIdField);
        form.add(typeField);
        form.add(nameField);
        form.add(new AjaxSubmitLink("submit") {
            @Override
            protected void onSubmit(AjaxRequestTarget art, Form form) {
                int id = idField.getModelObject();
                int parentId;
                String type = typeField.getModelObject();
                String name = nameField.getModelObject();
                if (name == null || name.trim().isEmpty()) {
                    art.appendJavaScript("alert('Необходимо указать название');");
                    return;
                }
                if(id == 0) {
                    if("w".equals(type)) {
                        TheApp.getTheApp().config.workshops.addNew(name);
                    } else if("s".equals(type)) {
                        parentId = parentIdField.getModelObject();
                        if(parentId != 0) {
                            Workshop ws = TheApp.getTheApp().config.workshops.getById(parentId);
                            if(ws != null)
                                ws.sites.addNew(name);
                        }
                    }
                } else {
                    if("w".equals(type)) {
                        Workshop ws = TheApp.getTheApp().config.workshops.getById(id);
                        if(ws != null)
                            ws.name = name;
                    } else if("s".equals(type)) {
                        parentId = parentIdField.getModelObject();
                        Workshop ws = TheApp.getTheApp().config.workshops.getById(parentId);
                        if(ws != null) {
                            Site site = ws.sites.getById(id);
                            if(site != null)
                                site.name = name;
                        }
                    }
                }
                TheApp.getTheApp().config.save();
                setResponsePage(LocationsPage.class);
            }
        });
    }
    public void fillCamList(RepeatingView view) {
        TheApp theApp = TheApp.getTheApp();
        Cams cams = TheApp.getTheApp().config.cams;
        Collections.sort(cams.cams, (Cam left, Cam right) -> left.name.compareTo(right.name));
        for(Cam cam : cams.cams) {
            String camName = String.format("[#%d] %s",
                    cam.cam_id, cam.name);
            Location loc = theApp.getLocationByCamId(cam.cam_id);
            if(loc != null) {
                camName += String.format(" - %s@%s", loc.site.name, loc.ws.name);
            }
            Label c = new Label(view.newChildId(), camName);
            c.add(new AttributeModifier("value", cam.cam_id));
            view.add(c);
        }
    }
    public void fillList(RepeatingView view, HashMap<Integer, ArrayList<Cam>> camMap) {
        Workshops wss = TheApp.getTheApp().config.workshops;
        Collections.sort(wss.workshops, (Workshop left, Workshop right) -> left.name.compareTo(right.name));
        for(Workshop ws : wss.workshops) {
            AbstractItem item = new AbstractItem(view.newChildId());
            item.add(new AttributeModifier("class", "workshop"));
            item.add(new AttributeModifier("data-id", ws.id));
            view.add(item);
            Label name = new Label("name", ws.name);
            name.add(new AttributeModifier("class", "workshop-name"));
            item.add(name);
            Collections.sort(ws.sites.sites, (Site left, Site right) -> left.name.compareTo(right.name));
            for(Site site : ws.sites.sites) {
                item = new AbstractItem(view.newChildId());
                item.add(new AttributeModifier("class", "site"));
                item.add(new AttributeModifier("data-id", site.id));
                view.add(item);
                name = new Label("name", site.name);
                name.add(new AttributeModifier("class", "site-name"));
                item.add(name);
                ArrayList<Cam> cams = camMap.get(site.id);
                if(cams != null) {
                    Collections.sort(cams, (Cam left, Cam right) -> left.name.compareTo(right.name));
                    for(Cam cam : cams) {
                        item = new AbstractItem(view.newChildId());
                        item.add(new AttributeModifier("class", "cam"));
                        item.add(new AttributeModifier("data-id", cam.cam_id));
                        view.add(item);
                        name = new Label("name", cam.name);
                        name.add(new AttributeModifier("class", "cam-name"));
                        item.add(name);
                    }
                }
            }
        }
    }
    public void removeCamsFromSite(int site_id) throws SQLException {
        for(Cam cam : TheApp.getTheApp().config.cams.cams) {
            if(cam.site_id == site_id) {
                cam.site_id = 0;
            }
        }
        TheApp.getTheApp().removeCamsFromSite(site_id);
    }
    public void removeCamsFromWS(int id) throws SQLException {
        for(Workshop ws : TheApp.getTheApp().config.workshops.workshops) {
            if(ws.id == id) {
                for(Site site : ws.sites.sites) {
                    removeCamsFromSite(site.id);
                }
            }
        }
    }
    public void getParams(PageParameters params) {
        try {
        } catch(Exception ex) {
            logger.error("", ex);
        }
    }
}
