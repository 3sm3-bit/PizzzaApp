//
//  Inject.swift
//  iosApp
//
//  Created by Developer on 12/09/26.
//

import CoreDomain

@MainActor
func registerDependencies() {
    let uiTayResolver = Resolver.shared
    assembleViewModel(uiTayResolver: uiTayResolver)
}
