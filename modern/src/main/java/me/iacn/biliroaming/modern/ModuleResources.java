package me.iacn.biliroaming.modern;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;

final class ModuleResources {
    private final Resources resources;
    ModuleResources(Context host, ApplicationInfo info) throws PackageManager.NameNotFoundException {
        resources = host.getPackageManager().getResourcesForApplication(info);
        if (!info.packageName.equals(resources.getResourcePackageName(info.descriptionRes))
                || text(info.descriptionRes).isEmpty()) {
            throw new Resources.NotFoundException("Invalid module resources");
        }
    }
    String text(int id) { return resources.getString(id); }
    String[] strings(int id) { return resources.getStringArray(id); }
}
