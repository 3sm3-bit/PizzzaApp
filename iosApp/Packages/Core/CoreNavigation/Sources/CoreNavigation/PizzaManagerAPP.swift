//
//  PizzaManagerAPP.swift
//  CoreNavigation
//
//  Created by Developer on 12/09/26.
//
//  Estado global del flujo de la app (pantalla raíz, loading y error global).
//  La vista raíz que decide qué pantalla mostrar (`AppContentView`) vive en
//  el target de la app, porque es la que conoce a todas las features.
//

import Foundation
import Combine

public final class PizzaManagerAPP: ObservableObject {
    @Published public var currentScreen: ContentViewScreen? = .splash
    @Published public var isLoading: Bool = false
    @Published public var hbError: Bool = false
    /// `true` si hay un usuario con sesión iniciada. Sin sesión la app funciona
    /// en modo invitado: se puede ver el menú y armar el carrito, pero pagar y
    /// ver pedidos piden iniciar sesión (directriz 5.1.1(v) de App Store).
    @Published public var isLoggedIn: Bool = false

    public init() {}

    /// Abre la pantalla de login. Desde ahí se puede volver al menú sin cuenta.
    public func requestLogin() {
        currentScreen = .auth
    }

    /// Marca la sesión como iniciada y vuelve al menú.
    public func didLogin() {
        isLoggedIn = true
        currentScreen = .home
    }

    /// Marca la sesión como cerrada y deja al usuario en el menú como invitado.
    public func didLogout() {
        isLoggedIn = false
        currentScreen = .home
    }
}

public enum ContentViewScreen: Hashable {
    case splash
    case auth
    case home
}
