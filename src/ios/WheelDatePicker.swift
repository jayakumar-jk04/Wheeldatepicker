import UIKit

@objc(WheelDatePicker)
class WheelDatePicker: CDVPlugin {

    private static let formatter: DateFormatter = {
        let f = DateFormatter()
        f.locale = Locale(identifier: "en_US_POSIX")
        f.dateFormat = "yyyy-MM-dd"
        return f
    }()

    @objc(show:)
    func show(_ command: CDVInvokedUrlCommand) {
        let opts = command.argument(at: 0) as? [String: Any] ?? [:]
        let fmt = WheelDatePicker.formatter

        func parse(_ key: String) -> Date? {
            guard let s = opts[key] as? String else { return nil }
            return fmt.date(from: s)
        }

        let sheet = WheelDateSheet(date: parse("date") ?? Date(),
                                   min: parse("min"),
                                   max: parse("max"))

        sheet.onDone = { [weak self] date in
            let result = CDVPluginResult(status: CDVCommandStatus_OK,
                                         messageAs: fmt.string(from: date))
            self?.commandDelegate.send(result, callbackId: command.callbackId)
        }
        sheet.onCancel = { [weak self] in
            let result = CDVPluginResult(status: CDVCommandStatus_ERROR,
                                         messageAs: "cancelled")
            self?.commandDelegate.send(result, callbackId: command.callbackId)
        }

        DispatchQueue.main.async {
            self.viewController.present(sheet, animated: true)
        }
    }
}

/// Bottom sheet with a toolbar (Cancel / Done) and a wheel-style UIDatePicker.
final class WheelDateSheet: UIViewController {

    var onDone: ((Date) -> Void)?
    var onCancel: (() -> Void)?

    private let picker = UIDatePicker()
    private let initialDate: Date
    private let minDate: Date?
    private let maxDate: Date?

    init(date: Date, min: Date?, max: Date?) {
        self.initialDate = date
        self.minDate = min
        self.maxDate = max
        super.init(nibName: nil, bundle: nil)
        modalPresentationStyle = .overFullScreen
        modalTransitionStyle = .crossDissolve
    }

    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = UIColor.black.withAlphaComponent(0.4)

        // Tap outside the sheet to cancel
        let dim = UIButton(type: .custom)
        dim.frame = view.bounds
        dim.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        dim.addTarget(self, action: #selector(cancelTapped), for: .touchUpInside)
        view.addSubview(dim)

        let background: UIColor
        if #available(iOS 13.0, *) { background = .systemBackground } else { background = .white }

        let container = UIView()
        container.backgroundColor = background
        container.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(container)

        let toolbar = UIToolbar()
        toolbar.translatesAutoresizingMaskIntoConstraints = false
        toolbar.items = [
            UIBarButtonItem(barButtonSystemItem: .cancel, target: self, action: #selector(cancelTapped)),
            UIBarButtonItem(barButtonSystemItem: .flexibleSpace, target: nil, action: nil),
            UIBarButtonItem(barButtonSystemItem: .done, target: self, action: #selector(doneTapped))
        ]

        picker.datePickerMode = .date
        if #available(iOS 13.4, *) {
            picker.preferredDatePickerStyle = .wheels
        }
        picker.minimumDate = minDate
        picker.maximumDate = maxDate
        picker.date = initialDate
        picker.translatesAutoresizingMaskIntoConstraints = false

        container.addSubview(toolbar)
        container.addSubview(picker)

        let guide = view.safeAreaLayoutGuide
        NSLayoutConstraint.activate([
            container.leadingAnchor.constraint(equalTo: view.leadingAnchor),
            container.trailingAnchor.constraint(equalTo: view.trailingAnchor),
            container.bottomAnchor.constraint(equalTo: view.bottomAnchor),

            toolbar.topAnchor.constraint(equalTo: container.topAnchor),
            toolbar.leadingAnchor.constraint(equalTo: container.leadingAnchor),
            toolbar.trailingAnchor.constraint(equalTo: container.trailingAnchor),

            picker.topAnchor.constraint(equalTo: toolbar.bottomAnchor),
            picker.leadingAnchor.constraint(equalTo: container.leadingAnchor),
            picker.trailingAnchor.constraint(equalTo: container.trailingAnchor),
            picker.bottomAnchor.constraint(equalTo: guide.bottomAnchor)
        ])
    }

    @objc private func doneTapped() {
        let chosen = picker.date
        dismiss(animated: true) { self.onDone?(chosen) }
    }

    @objc private func cancelTapped() {
        dismiss(animated: true) { self.onCancel?() }
    }
}
