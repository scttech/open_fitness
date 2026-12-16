import Toybox.Communications;
import Toybox.Graphics;
import Toybox.Lang;
import Toybox.PersistedContent;
import Toybox.System;
import Toybox.WatchUi;

// Asks the phone for a workout over Bluetooth and saves it with the watch's own workouts.
class DownloadView extends WatchUi.View {
    private const URL = "http://127.0.0.1:8765/workout.fit";

    private var _message as String = "";
    private var _workout = null;
    private var _busy as Boolean = false;

    function initialize() {
        View.initialize();
        _message = WatchUi.loadResource(Rez.Strings.Ready) as String;
    }

    // START: opens the saved workout if there is one, otherwise downloads it.
    function select() as Void {
        if (_busy) {
            return;
        }
        if (_workout != null) {
            System.exitTo(_workout.toIntent());
            return;
        }
        _busy = true;
        show(WatchUi.loadResource(Rez.Strings.Loading) as String);
        Communications.makeWebRequest(URL, null, {
            :method => Communications.HTTP_REQUEST_METHOD_GET,
            :responseType => Communications.HTTP_RESPONSE_CONTENT_TYPE_FIT
        }, method(:onDownload));
    }

    function onDownload(code as Number,
            data as Null or ByteArray or Dictionary or String or PersistedContent.Iterator) as Void {
        _busy = false;
        if (code != 200) {
            show(Lang.format(WatchUi.loadResource(Rez.Strings.Failed) as String, [code]));
            return;
        }
        _workout = (data instanceof PersistedContent.Iterator) ? data.next() : null;
        var text = (_workout == null) ? Rez.Strings.NothingSaved : Rez.Strings.Saved;
        show(WatchUi.loadResource(text) as String);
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

class DownloadDelegate extends WatchUi.BehaviorDelegate {
    private var _view as DownloadView;

    function initialize(view as DownloadView) {
        BehaviorDelegate.initialize();
        _view = view;
    }

    function onSelect() {
        _view.select();
        return true;
    }
}
