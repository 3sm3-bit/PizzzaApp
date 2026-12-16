//
//  ErrorGeneric.swift
//  CoreDomain
//
//  Created by Developer on 12/09/26.
//

public struct ErrorGenericModel: Codable {
    public var code: String = ""
    public var title: String = ""
    public var message: String = ""

    public init(code: String = "", title: String = "", message: String = "") {
        self.code = code
        self.title = title
        self.message = message
    }
}
