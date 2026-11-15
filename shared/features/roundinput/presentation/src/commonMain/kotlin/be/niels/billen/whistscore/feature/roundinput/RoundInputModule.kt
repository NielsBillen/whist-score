package be.niels.billen.whistscore.feature.roundinput

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val roundInputModule =
    module {
        // lambda form, not viewModelOf(::RoundInputViewModel): the reified inline overload emits an
        // $$inlined class whose SourceFile points into koin, which the dependency-analysis
        // plugin can't map back to a source set (upstream bug #1951).
        //
        // RoundInputViewModel is a per-route factory: the caller passes the round to edit
        // (or nothing for add) as a parameter. The trailing get() resolves that parameter,
        // while the first two resolve the repositories from the container.
        viewModel { RoundInputViewModel(get(), get(), get()) }
    }
