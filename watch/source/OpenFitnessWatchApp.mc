import Toybox.Application;
import Toybox.WatchUi;

class OpenFitnessWatchApp extends Application.AppBase {
    function initialize() {
        AppBase.initialize();
    }

    function getInitialView() {
        var view = new SyncView();
        return [view, new SyncDelegate(view)];
    }
}
