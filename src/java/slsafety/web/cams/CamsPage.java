package slsafety.web.cams;
import java.util.ArrayList;
import java.util.Collections;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.form.AjaxSubmitLink;
import org.apache.wicket.authroles.authorization.strategies.role.Roles;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.CheckBox;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.HiddenField;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.list.AbstractItem;
import org.apache.wicket.markup.repeater.RepeatingView;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.IRequestParameters;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.app.Session;
import slsafety.app.TheApp;
import slsafety.app.config.Cam;
import slsafety.app.config.Config;
import slsafety.app.config.Location;
import slsafety.web.BasePage;
@AuthorizeInstantiation(Roles.ADMIN)
public class CamsPage extends BasePage {
    public static final Logger logger = LoggerFactory.getLogger(CamsPage.class);
    public CamsPage(PageParameters params) {
        super(params);
        TheApp theApp = TheApp.getTheApp();
        Session session = Session.get(this);
        Config config = TheApp.getTheApp().getConfig();
        synchronized (config) {
            ArrayList<Cam> cams = config.cams.cams;
            Collections.sort(cams, (Cam left, Cam right) -> left.name.compareTo(right.name));
            RepeatingView view = new RepeatingView("cam");
            add(view);
            for (Cam cam : cams) {
                AbstractItem viewItem = new AbstractItem(view.newChildId());
                viewItem.add(new AttributeModifier("data-id", cam.cam_id));
                viewItem.add(new AttributeModifier("data-host", cam.host));
                viewItem.add(new AttributeModifier("data-user", cam.user));
                viewItem.add(new AttributeModifier("data-pass", cam.pass));
                viewItem.add(new AttributeModifier("data-standby", cam.standby));
                viewItem.add(new AttributeModifier("data-va_id", cam.va_id));
                viewItem.add(new Label("name", cam.name));
                Location loc = theApp.getLocationByCamId(cam.cam_id);
                viewItem.add(new Label("location",
                        loc == null ? "" : String.format("%s@%s", loc.site.name, loc.ws.name)));
                viewItem.add(new Label("va_id",
                        cam.va_id == 0 ? "" : String.valueOf(cam.va_id)));
                view.add(viewItem);
            }
        }
        add(new EditForm("form"));
    }
    static class EditForm extends Form {
        public EditForm(String id) {
            super(id);
            HiddenField<Integer> idField = new HiddenField<>("dlgId", Model.of(0));
            TextField<String> nameField = new TextField<>("dlgName", Model.of(""));
            TextField<String> hostField = new TextField<>("dlgHost", Model.of(""));
            TextField<String> userField = new TextField<>("dlgUser", Model.of(""));
            TextField<String> passField = new TextField<>("dlgPass", Model.of(""));
            CheckBox standbyField = new CheckBox("dlgStandby", Model.of(false));
            TextField<Integer> va_idField = new TextField<>("dlg_va_id", Model.of(0));
            add(idField);
            add(nameField);
            add(hostField);
            add(userField);
            add(passField);
            add(standbyField);
            add(va_idField);
            add(new AjaxSubmitLink("submit") {
                @Override
                protected void onSubmit(AjaxRequestTarget art, Form form) {
                    IRequestParameters params = RequestCycle.get().getRequest().getRequestParameters();
                    ArrayList<Integer> sites = new ArrayList<Integer>();
                    int id = idField.getModelObject();
                    String name = nameField.getModelObject();
                    String host = hostField.getModelObject();
                    String user = userField.getModelObject();
                    String pass = passField.getModelObject();
                    boolean standby = standbyField.getModelObject();
                    int va_id = va_idField.getModelObject();
                    Config config = TheApp.getTheApp().getConfig();
                    synchronized (config) {
                        ArrayList<Cam> cams = config.cams.cams;
                        Cam curCam = null;
                        for (Cam cam : cams) {
                            if (cam.cam_id == id) {
                                curCam = cam;
                            }
                        }
                        if (curCam != null) {
                            curCam.host = host;
                            curCam.user = user;
                            curCam.pass = pass;
                            curCam.standby = standby;
                            curCam.va_id = va_id;
                            TheApp.getTheApp().updateCam(curCam);
                        }
                    }
                    setResponsePage(CamsPage.class);
                }
            });
        }
    }
    public void getParams(PageParameters params) {
        try {
        } catch(Exception ex) {
            logger.error("", ex);
        }
    }
}
