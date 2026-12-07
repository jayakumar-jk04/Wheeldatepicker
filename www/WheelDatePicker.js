
var exec = require('cordova/exec');

/**
 * Show a wheel date picker.
 * @param {Object}   opts    { date: 'yyyy-MM-dd', min: 'yyyy-MM-dd', max: 'yyyy-MM-dd' } (all optional)
 * @param {Function} success called with the chosen date as 'yyyy-MM-dd'
 * @param {Function} error   called with 'cancelled' or an error message
 */
exports.show = function (opts, success, error) {
  exec(success, error, 'WheelDatePicker', 'show', [opts || {}]);
};
