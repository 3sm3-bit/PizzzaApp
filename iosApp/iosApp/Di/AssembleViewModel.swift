//
//  AssembleViewModel.swift
//  iosApp
//
//  Created by Developer on 12/09/26.
//
import CoreDomain
import FeatureAuth
import FeatureHome

func assembleViewModel(uiTayResolver: Resolver) {
    uiTayResolver.register(AppViewModel.self) {MainActor.assumeIsolated {AppViewModel()}}
    uiTayResolver.register(AuthViewModel.self) {MainActor.assumeIsolated {AuthViewModel()}}
    uiTayResolver.register(HomeViewModel.self) {MainActor.assumeIsolated {HomeViewModel()}}
}
