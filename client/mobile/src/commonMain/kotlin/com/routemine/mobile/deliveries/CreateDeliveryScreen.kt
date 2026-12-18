package com.routemine.mobile.deliveries

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.routemine.mobile.deliveries.DeliveryForm.Step
import com.routemine.mobile.maps.Dropoff
import com.routemine.mobile.maps.MapButton
import com.routemine.mobile.maps.MapPin
import com.routemine.mobile.ui.*

@Composable
internal fun CreateDeliveryScreen(model: DeliveryViewModel, back: () -> Unit, created: (String) -> Unit) {
    val state by model.request.collectAsStateWithLifecycle()
    val form by model.form.collectAsStateWithLifecycle()
    val createdId by model.createdId.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val step = form.step
    val enabled = state.pending == null && !state.uncertain && createdId == null
    LaunchedEffect(createdId) { createdId?.let(created) }
    LaunchedEffect(state.fields) {
        val invalid = Step.entries.firstOrNull { it.fields.any(state.fields::contains) }
        if (invalid != null) model.form.value = form.copy(step = invalid, validate = true)
    }
    fun edit(input: DeliveryForm) {
        if (!enabled) return
        model.form.value = input
        model.clearError()
    }
    fun go(target: Step, editingReview: Boolean = false) {
        focus.clearFocus()
        edit(form.copy(step = target, validate = false, editingReview = editingReview))
    }
    fun previous() {
        if (step == Step.PARCEL) back() else go(Step.entries[step.ordinal - 1])
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = step != Step.PARCEL,
        onBackCompleted = { if (enabled) previous() },
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        PageHeader("Новый заказ", state, back = if (step == Step.PARCEL) back else null, inset = false)
        WizardSteps(step.ordinal, Step.entries.map { it.title })
        Row(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            key(step) {
                val enter = remember { Animatable(0f) }
                LaunchedEffect(Unit) { enter.animateTo(1f, tween(190)) }
                val scroll = rememberScrollState()
                LaunchedEffect(state.error) { if (state.error != null) scroll.scrollTo(0) }
                Column(
                    Modifier.weight(1f).verticalScroll(scroll).graphicsLayer {
                        alpha = enter.value
                        translationY = 10.dp.toPx() * (1f - enter.value)
                    }.padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Feedback(state, if (state.canCheckCreation) model::checkCreation else null, "Проверить ещё раз")
                    if (step == Step.REVIEW) {
                        StepIntro("Всё верно?", "После создания заказ появится в списке «Новые».")
                        OrderReview(form, enabled) { go(it, editingReview = true) }
                    } else {
                        OrderFields(form, state, ::edit)
                    }
                }
            }
            if (Wide.current && step != Step.REVIEW) {
                Column(Modifier.width(264.dp).verticalScroll(rememberScrollState())) { OrderSummary(form) }
            }
        }
        WizardActions(step != Step.PARCEL, enabled, ::previous) {
            Action(if (form.editingReview) "К проверке" else step.action, enabled) {
                when {
                    step == Step.REVIEW -> model.create()
                    step.fields.any(form.errors::containsKey) -> edit(form.copy(validate = true))
                    form.editingReview -> go(Step.REVIEW)
                    else -> go(Step.entries[step.ordinal + 1])
                }
            }
        }
    }
}

@Composable
private fun StepIntro(title: String, hint: String) {
    Column {
        Title(title)
        Note(hint)
    }
}

@Composable
private fun OrderFields(form: DeliveryForm, state: RequestModel.State, edit: (DeliveryForm) -> Unit) {
    val errors = if (form.validate) form.errors else emptyMap()
    fun error(key: String) = state.field(key, errors[key])
    when (form.step) {
        Step.PARCEL -> {
            StepIntro("Что нужно доставить?", "Опишите посылку и выберите её вес.")
            Panel {
                Field("Что доставить", form.description, error("description")) { edit(form.copy(description = it)) }
                WeightField(form.weight, error("weightGrams")) { edit(form.copy(weight = it)) }
            }
        }
        Step.RECIPIENT -> {
            StepIntro("Кому передать посылку?", "Укажите контакты получателя и придумайте код вручения.")
            Panel {
                Field("Имя получателя", form.name, error("recipientName")) { edit(form.copy(name = it)) }
                PhoneField(form.phone, error("recipientPhone")) { edit(form.copy(phone = it)) }
                Field("Код вручения", form.code, error("confirmationCode"), KeyboardType.Number) { edit(form.copy(code = it)) }
                Note("От 4 до 8 цифр. Передайте код получателю. После создания заказа он будет скрыт.")
            }
        }
        Step.ADDRESSES -> {
            StepIntro("Откуда и куда ехать?", "Выберите готовые места, отметьте точки на карте или введите координаты.")
            Panel { PointField("Откуда забрать", form.pickup, form.validate) { edit(form.copy(pickup = it)) } }
            Panel { PointField("Куда доставить", form.dropoff, form.validate) { edit(form.copy(dropoff = it)) } }
        }
        Step.REVIEW -> Unit
    }
}

@Composable
private fun OrderSummary(form: DeliveryForm) {
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Symbol("orders", Blue)
            Title("Ваш заказ")
        }
        HorizontalDivider()
        Note("Посылка")
        Text(form.description.trim().ifEmpty { "Не указана" }, style = MaterialTheme.typography.titleMedium,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        form.weight.toLongOrNull()?.let { Badge(weight(it)) }
        HorizontalDivider()
        Note("Получатель")
        Title(form.name.trim().ifEmpty { "Не указан" })
        HorizontalDivider()
        Note("Забрать")
        Title(form.pickup.point?.label ?: "Не указано")
        Note("Доставить")
        Title(form.dropoff.point?.label ?: "Не указано")
    }
}

@Composable
private fun OrderReview(form: DeliveryForm, enabled: Boolean, change: (Step) -> Unit) {
    val pickup = form.pickup.point ?: return
    val dropoff = form.dropoff.point ?: return
    @Composable
    fun heading(step: Step, icon: String) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Symbol(icon, Blue)
            Box(Modifier.weight(1f)) { Title(step.title) }
            TextButton(onClick = { change(step) }, enabled = enabled) { Text("Изменить") }
        }
    }
    val contents: @Composable () -> Unit = {
        Panel {
            heading(Step.PARCEL, "orders")
            Text(form.description.trim())
            Badge(weight(form.weight.toLong()))
            HorizontalDivider()
            heading(Step.RECIPIENT, "couriers")
            Text(form.name.trim())
            RecipientPhone(form.phone)
            Note("Код вручения задан. Не забудьте передать его получателю.")
        }
    }
    val addresses: @Composable () -> Unit = {
        Panel {
            heading(Step.ADDRESSES, "route")
            Note("Забрать")
            Text(pickup.label)
            Note("Доставить")
            Text(dropoff.label)
            MapButton("Показать на карте", "Адреса заказа", listOf(MapPin(pickup, "1", Blue), MapPin(dropoff, "2", Dropoff)))
        }
    }
    if (Wide.current) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.weight(1f)) { contents() }
            Box(Modifier.weight(1f)) { addresses() }
        }
    } else {
        contents()
        addresses()
    }
}
