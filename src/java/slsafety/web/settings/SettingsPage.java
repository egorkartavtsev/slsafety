package slsafety.web.settings;
import org.apache.wicket.authroles.authorization.strategies.role.Roles;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.markup.html.form.Button;
import org.apache.wicket.markup.html.form.CheckBox;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.PasswordTextField;
import org.apache.wicket.markup.html.form.RequiredTextField;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.app.TheApp;
import slsafety.app.config.Config;
import slsafety.web.BasePage;
import slsafety.web.list.ListPage;
@AuthorizeInstantiation(Roles.ADMIN)
public class SettingsPage extends BasePage {
    public static final Logger logger = LoggerFactory.getLogger(SettingsPage.class);
    public static class SettingsForm extends Form {
        public SettingsForm(String id, IModel model) {
            super(id, model);
            TheApp theApp = TheApp.getTheApp();
            add(new RequiredTextField("email.host"));
            add(new RequiredTextField("email.port", Integer.class));
            add(new RequiredTextField("email.from"));
            add(new RequiredTextField("email.login"));
            add(new RequiredTextField("email.password"));
            add(new CheckBox("email.addImage"));
            add(new RequiredTextField("upload.scenario_id", Integer.class));
            add(new RequiredTextField("upload.project_id", Integer.class));
            add(new RequiredTextField("upload.host"));
            add(new RequiredTextField("upload.host_ctrl"));
            add(new TextField("upload.login", String.class).setRequired(false));
            add(new PasswordTextField("upload.password").setResetPassword(false).setRequired(false));
            add(new Button("ok") {
                public void onSubmit() {
                    TheApp.getTheApp().config.save();
                    setResponsePage(ListPage.class);
                }
            });
            Button cancel;
            add(cancel = new Button("cancel") {
                public void onSubmit() {
                    setResponsePage(ListPage.class);
                }
            });
            cancel.setDefaultFormProcessing(false);
        }
    }
    public SettingsPage(PageParameters params) {
        super(params);
        TheApp theApp = TheApp.getTheApp();
        Config cfg = theApp.getConfig();
        SettingsForm form = new SettingsForm("settingsForm", new CompoundPropertyModel<>(cfg));
        add(form);
    }
}
