import Toybox.Communications;
import Toybox.Graphics;
import Toybox.Lang;
import Toybox.PersistedContent;
import Toybox.WatchUi;

// Brings this week's runs over from the phone. Only workouts this app saved can be listed or removed
// by it, so workouts from anywhere else are never touched.
class SyncView extends WatchUi.View {
    private const HOST = "http://127.0.0.1:8765";

    private var _message as String = "";
    private var _paths as Array = [];
    private var _done as Number = 0;
    private var _busy as Boolean = false;

    function initialize() {
        View.initialize();
        _message = text(Rez.Strings.Ready);
    }

    function start() as Void {
        if (_busy) {
            return;
        }
        _busy = true;
        show(text(Rez.Strings.Loading));
        Communications.makeWebRequest(HOST + "/week.json", null, {
            :method => Communications.HTTP_REQUEST_METHOD_GET,
            :responseType => Communications.HTTP_RESPONSE_CONTENT_TYPE_JSON
        }, method(:onList));
    }

    function onList(code as Number,
            data as Null or ByteArray or Dictionary or String or PersistedContent.Iterator) as Void {
        if (code != 200 || !(data instanceof Dictionary) || !(data["runs"] instanceof Array)) {
            // Nothing has been removed yet.
            fail(code);
            return;
        }
        _paths = data["runs"] as Array;
        _done = 0;
        removeOld();
        next();
    }

    // Old ones go before new ones arrive, because the watch only holds so many.
    private function removeOld() as Void {
        var saved = PersistedContent.getAppWorkouts();
        var old = [];
        var workout = saved.next();
        while (workout != null) {
            old.add(workout);
            workout = saved.next();
        }
        for (var i = 0; i < old.size(); i++) {
            old[i].remove();
        }
    }

    private function next() as Void {
        if (_done >= _paths.size()) {
            _busy = false;
            show(Lang.format(text(Rez.Strings.Saved), [_done]));
            return;
        }
        show(Lang.format(text(Rez.Strings.Progress), [_done + 1, _paths.size()]));
        Communications.makeWebRequest(HOST + _paths[_done], null, {
            :method => Communications.HTTP_REQUEST_METHOD_GET,
            :responseType => Communications.HTTP_RESPONSE_CONTENT_TYPE_FIT
        }, method(:onRun));
    }

    function onRun(code as Number,
            data as Null or ByteArray or Dictionary or String or PersistedContent.Iterator) as Void {
        if (code != 200 || !(data instanceof PersistedContent.Iterator) || data.next() == null) {
            fail(code);
            return;
        }
        _done++;
        next();
    }

    private function fail(code as Number) as Void {
        _busy = false;
        show(Lang.format(text(Rez.Strings.Failed), [code]));
    }

    private function text(id as ResourceId) as String {
        return WatchUi.loadResource(id) as String;
    }

    private function show(message as String) as Void {
        _message = message;
        WatchUi.requestUpdate();
    }

    function onUpdate(dc as Graphics.Dc) as Void {
        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_BLACK);
        dc.clear();
        dc.drawText(dc.getWidth() / 2, dc.getHeight() / 2, Graphics.FONT_SMALL, _message,
            Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);
    }
}

class SyncDelegate extends WatchUi.BehaviorDelegate {
    private var _view as SyncView;

    function initialize(view as SyncView) {
        BehaviorDelegate.initialize();
        _view = view;
    }

    function onSelect() {
        _view.start();
        return true;
    }
}
