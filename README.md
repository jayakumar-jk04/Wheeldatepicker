# Wheeldatepicker-
# cordova-plugin-wheeldatepicker

Wheel-style date picker for OutSystems 11 mobile apps.

- **iOS:** `UIDatePicker` with `preferredDatePickerStyle = .wheels` (iOS 13.4+) in a bottom sheet
- **Android:** three `NumberPicker` wheels (day, month, year) in a dialog
- Dates are exchanged as `yyyy-MM-dd` strings, which avoids timezone shifts

## API

```js
cordova.plugins.WheelDatePicker.show(
  { date: "2026-12-07", min: "2020-01-01", max: "2030-12-31" }, // all optional
  function (value) { /* "yyyy-MM-dd" */ },
  function (err)   { /* "cancelled" or error text */ }
);
```

## OutSystems 11 setup

1. In Service Studio, open the module's Extensibility Configurations and add:

```json
{
  "plugin": {
    "url": "https://github.com/<you>/cordova-plugin-wheeldatepicker.git#main"
  }
}
```

2. Create a client action with a JavaScript node:

```js
var fmt = function (d) { return d && d !== "1900-01-01" ? d : undefined; };
cordova.plugins.WheelDatePicker.show(
  { date: fmt($parameters.InitialDate), min: fmt($parameters.MinDate), max: fmt($parameters.MaxDate) },
  function (value) { $parameters.SelectedDate = value; $parameters.Cancelled = false; $resolve(); },
  function (err)   { $parameters.Cancelled = true; $resolve(); }
);
```

Use `FormatDateTime(date, "yyyy-MM-dd")` for the inputs and `TextToDate(SelectedDate)` for the output.

3. Build with MABS and test on a real device.
