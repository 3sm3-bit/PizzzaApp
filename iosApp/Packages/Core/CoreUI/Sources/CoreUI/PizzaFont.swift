import SwiftUI

public extension Font {
    private enum CustomFont: String {
        case allerBold = "Aller-BoldItalic"
    }
    
    static func aller(_ size: CGFloat) -> Font {
        .custom(CustomFont.allerBold.rawValue, size: size)
    }
}
