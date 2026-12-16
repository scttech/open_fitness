import Toybox.Application;
import Toybox.WatchUi;

class OpenFitnessWatchApp extends Application.AppBase {
    function initialize() {
        AppBase.initialize();
    }

    function getInitialView() {
        var view = new DownloadView();
        return [view, new DownloadDelegate(view)];
    }
}
