package com.androidide.templates;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Extensible registry of project templates available in the creation screen. */
public final class TemplateRegistry {

    private static final Map<String, ProjectTemplate> TEMPLATES = new LinkedHashMap<>();

    static {
        register(new BasicActivityTemplate());
        register(new NavigationDrawerTemplate());
        register(new BottomNavigationTemplate());
        register(new EmptyProjectTemplate());
    }

    private TemplateRegistry() {}

    public static void register(ProjectTemplate template) {
        TEMPLATES.put(template.getId(), template);
    }

    public static List<ProjectTemplate> all() {
        return Collections.unmodifiableList(new ArrayList<>(TEMPLATES.values()));
    }

    public static ProjectTemplate get(String id) {
        ProjectTemplate template = TEMPLATES.get(id);
        return template != null ? template : TEMPLATES.get("basic");
    }
}
