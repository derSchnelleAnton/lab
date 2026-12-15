package edu.mci.labgroup3.player_client.views.layouts;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Layout;
import edu.mci.labgroup3.player_client.views.ServerListView;

@Layout
public class MainLayout extends AppLayout {
    private static final String APP_TITLE = "Das verrückte Labyrinth";

    public MainLayout() {
        addToNavbar(new DrawerToggle(), new H1(APP_TITLE));
        addToDrawer(configureSideNav());
    }

    private SideNav configureSideNav() {
        SideNav sideNav = new SideNav();
        sideNav.addItem(new SideNavItem("Spielserver beitreten", ServerListView.class, VaadinIcon.SERVER.create()));
        return sideNav;
    }
}
