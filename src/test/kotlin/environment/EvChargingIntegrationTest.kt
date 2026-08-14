package environment

import model.BatteryImpl
import model.CarImpl
import model.HouseGridImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue


class EvChargingIntegrationTest {

    @Test
    fun `EV continua a caricare anche con batteria di casa quasi scarica`() {
        val battery = BatteryImpl(capacityKw = 10.0, initialChargeKw = 5.0)
        val house = HouseGridImpl(contractualGridPowerKw = 3.0, essentialLoadKw = 0.5)
        val car = CarImpl(batteryCapacityKwh = 50.0)
        car.plugIn()

        val pvAvailableKw = 4.0
        val deltaTimeHours = 1.0

        var carSocIncreasedAtLeastOnce = false

        var totalPvGeneratedKwh = 0.0
        var totalHouseConsumedKwh = 0.0
        var totalEvChargedKwh = 0.0
        var totalBatteryAbsorbedKwh = 0.0
        var totalBatteryProvidedKwh = 0.0
        var totalGridImportedKwh = 0.0
        var totalGridInjectedKwh = 0.0

        println("tick | variableLoad | evChargerKw | carSoc(prima->dopo) | batterySoc | netFlow")
        println("-----|--------------|-------------|----------------------|------------|--------")

        repeat(10) { i ->
            house.simulateOccupantBehavior()
            house.balanceEvCharging(pvAvailableKw, car.isPluggedIn)

            val socBefore = car.soc
            val evEnergyBefore = car.currentChargeKwh
            if (house.evChargerKw > 0 && car.isPluggedIn) {
                car.charge(house.evChargerKw, deltaTimeHours)
            }
            val socAfter = car.soc
            if (socAfter > socBefore) carSocIncreasedAtLeastOnce = true
            totalEvChargedKwh += car.currentChargeKwh - evEnergyBefore

            totalPvGeneratedKwh += pvAvailableKw * deltaTimeHours
            totalHouseConsumedKwh += house.currentConsumptionKw * deltaTimeHours

            val netFlow = pvAvailableKw - house.currentConsumptionKw
            if (netFlow < 0) {
                val needed = -netFlow
                val chargeBefore = battery.currentChargeKw
                battery.discharge(needed)
                val provided = chargeBefore - battery.currentChargeKw
                totalBatteryProvidedKwh += provided
                totalGridImportedKwh += (needed - provided)
            } else {
                val chargeBefore = battery.currentChargeKw
                battery.charge(netFlow)
                val absorbed = battery.currentChargeKw - chargeBefore
                totalBatteryAbsorbedKwh += absorbed
                totalGridInjectedKwh += (netFlow - absorbed)
            }

            println(
                "%4d | %12.2f | %11.2f | %6d%% -> %6d%%       | %9d%% | %7.2f".format(
                    i + 1,
                    house.variableLoadKw,
                    house.evChargerKw,
                    socBefore,
                    socAfter,
                    battery.soc,
                    netFlow
                )
            )
        }

        printSummary(
            totalPvGeneratedKwh, totalHouseConsumedKwh, totalEvChargedKwh,
            totalBatteryAbsorbedKwh, totalBatteryProvidedKwh,
            totalGridImportedKwh, totalGridInjectedKwh,
            finalBatterySoc = battery.soc, finalCarSoc = car.soc
        )

        assertTrue(
            carSocIncreasedAtLeastOnce,
            "L'auto deve riuscire a caricare almeno una volta anche con batteria di casa scarica"
        )
    }

    @Test
    fun `senza auto collegata la batteria segue PV e consumo casa`() {
        val battery = BatteryImpl(capacityKw = 10.0, initialChargeKw = 5.0)
        val house = HouseGridImpl(contractualGridPowerKw = 3.0, essentialLoadKw = 0.5)
        val car = CarImpl(batteryCapacityKwh = 50.0)
        // car NON collegata: pluggedIn false

        val pvAvailableKw = 2.0
        val deltaTimeHours = 1.0

        var totalPvGeneratedKwh = 0.0
        var totalHouseConsumedKwh = 0.0
        var totalBatteryAbsorbedKwh = 0.0
        var totalBatteryProvidedKwh = 0.0
        var totalGridImportedKwh = 0.0
        var totalGridInjectedKwh = 0.0

        println("tick | variableLoad | evChargerKw | consumptionKw | netFlow | batterySoc")
        println("-----|--------------|-------------|----------------|---------|-----------")

        repeat(10) { i ->
            house.simulateOccupantBehavior()
            house.balanceEvCharging(pvAvailableKw, car.isPluggedIn)

            // Coerente con lo scenario: nessuna ricarica EV deve avvenire
            assertEquals(0.0, house.evChargerKw, "Con auto scollegata evChargerKw deve restare 0")

            totalPvGeneratedKwh += pvAvailableKw * deltaTimeHours
            totalHouseConsumedKwh += house.currentConsumptionKw * deltaTimeHours

            val netFlow = pvAvailableKw - house.currentConsumptionKw
            if (netFlow < 0) {
                val needed = -netFlow
                val chargeBefore = battery.currentChargeKw
                battery.discharge(needed)
                val provided = chargeBefore - battery.currentChargeKw
                totalBatteryProvidedKwh += provided
                totalGridImportedKwh += (needed - provided)
            } else {
                val chargeBefore = battery.currentChargeKw
                battery.charge(netFlow)
                val absorbed = battery.currentChargeKw - chargeBefore
                totalBatteryAbsorbedKwh += absorbed
                totalGridInjectedKwh += (netFlow - absorbed)
            }

            println(
                "%4d | %12.2f | %11.2f | %14.2f | %7.2f | %9d%%".format(
                    i + 1, house.variableLoadKw, house.evChargerKw, house.currentConsumptionKw, netFlow, battery.soc
                )
            )
        }

        printSummary(
            totalPvGeneratedKwh, totalHouseConsumedKwh, totalEvChargedKwh = 0.0,
            totalBatteryAbsorbedKwh = totalBatteryAbsorbedKwh, totalBatteryProvidedKwh = totalBatteryProvidedKwh,
            totalGridImportedKwh = totalGridImportedKwh, totalGridInjectedKwh = totalGridInjectedKwh,
            finalBatterySoc = battery.soc, finalCarSoc = null
        )
    }

    @Test
    fun `batteria cresce fino a piena poi il surplus viene immesso in rete`() {
        val battery = BatteryImpl(capacityKw = 10.0, initialChargeKw = 0.0)
        val house = HouseGridImpl(contractualGridPowerKw = 3.0, essentialLoadKw = 0.5)

        val pvAvailableKw = 6.0 // Generazione abbondante
        val deltaTimeHours = 1.0

        var batteryReachedFull = false
        var gridInjectionOccurred = false

        var totalPvGeneratedKwh = 0.0
        var totalHouseConsumedKwh = 0.0
        var totalBatteryAbsorbedKwh = 0.0
        var totalGridInjectedKwh = 0.0

        println("tick | variableLoad | consumptionKw | netFlow | absorbedByBattery | injectedToGrid | batterySoc")
        println("-----|--------------|----------------|---------|--------------------|-----------------|-----------")

        repeat(10) { i ->
            house.simulateOccupantBehavior()
            house.balanceEvCharging(pvAvailableKw, false)

            totalPvGeneratedKwh += pvAvailableKw * deltaTimeHours
            totalHouseConsumedKwh += house.currentConsumptionKw * deltaTimeHours

            val netFlow = pvAvailableKw - house.currentConsumptionKw
            var absorbedByBattery = 0.0
            var injectedToGrid = 0.0

            if (netFlow > 0) {
                val chargeBefore = battery.currentChargeKw
                battery.charge(netFlow)
                absorbedByBattery = battery.currentChargeKw - chargeBefore
                injectedToGrid = netFlow - absorbedByBattery // quello che la batteria non riesce più ad assorbire va in rete
            } else {
                val needed = -netFlow
                battery.discharge(needed)
            }

            totalBatteryAbsorbedKwh += absorbedByBattery
            totalGridInjectedKwh += injectedToGrid

            if (battery.soc >= 100) batteryReachedFull = true
            if (injectedToGrid > 0.0) gridInjectionOccurred = true

            println(
                "%4d | %12.2f | %14.2f | %7.2f | %18.2f | %15.2f | %9d%%".format(
                    i + 1, house.variableLoadKw, house.currentConsumptionKw, netFlow,
                    absorbedByBattery, injectedToGrid, battery.soc
                )
            )
        }

        printSummary(
            totalPvGeneratedKwh, totalHouseConsumedKwh, totalEvChargedKwh = 0.0,
            totalBatteryAbsorbedKwh = totalBatteryAbsorbedKwh, totalBatteryProvidedKwh = 0.0,
            totalGridImportedKwh = 0.0, totalGridInjectedKwh = totalGridInjectedKwh,
            finalBatterySoc = battery.soc, finalCarSoc = null
        )

        assertTrue(batteryReachedFull, "La batteria dovrebbe raggiungere il 100% di carica")
        assertTrue(gridInjectionOccurred, "Una volta piena, il surplus in eccesso deve iniettarsi in rete")
    }


    private fun printSummary(
        totalPvGeneratedKwh: Double,
        totalHouseConsumedKwh: Double,
        totalEvChargedKwh: Double,
        totalBatteryAbsorbedKwh: Double,
        totalBatteryProvidedKwh: Double,
        totalGridImportedKwh: Double,
        totalGridInjectedKwh: Double,
        finalBatterySoc: Int,
        finalCarSoc: Int?
    ) {
        println()
        println("PV generato:              %8.2f kWh".format(totalPvGeneratedKwh))
        println("Consumato dalla casa:     %8.2f kWh".format(totalHouseConsumedKwh))
        println("Caricato sull'auto:       %8.2f kWh".format(totalEvChargedKwh))
        println("Assorbito dalla batteria: %8.2f kWh".format(totalBatteryAbsorbedKwh))
        println("Erogato dalla batteria:   %8.2f kWh".format(totalBatteryProvidedKwh))
        println("Importato dalla rete:     %8.2f kWh".format(totalGridImportedKwh))
        println("Immesso in rete:          %8.2f kWh".format(totalGridInjectedKwh))
        println("SoC batteria finale:      %8d%%".format(finalBatterySoc))
        if (finalCarSoc != null) {
            println("SoC auto finale:          %8d%%".format(finalCarSoc))
        }
    }
}