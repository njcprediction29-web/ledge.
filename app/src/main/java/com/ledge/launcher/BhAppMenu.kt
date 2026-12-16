menuApp?.let { a ->
    BhAppMenu(
        a, icon, pal, a.pkg in s.favs,
        onFav = { s.toggleFav(a.pkg); menuApp = null },
        onHide = { s.toggleHidden(a.pkg); menuApp = null },
        onUninstall = { go(ctx, Intent(Intent.ACTION_DELETE, Uri.parse("package:${a.pkg}"))); menuApp = null },
        onInfo = { go(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${a.pkg}"))); menuApp = null },
        onSettings = { go(ctx, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, a.pkg)); menuApp = null },
        onClose = { menuApp = null }
    )
}
