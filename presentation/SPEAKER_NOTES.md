# EcoPulse — Speaker Notes

**Split:** Member 1 Ali Shadi · Member 2 Adham Aamer · Member 3 Youssef Sherif · Member 4 Ahmed Antar.
Each member presents the parts they built (from `git log --all`). Move between slides with **→ / Space** and go back with **←**. **F** toggles full screen.

| Slides | Presenter |
|---|---|
| 1, 5, 6, 14 | Member 1 · Ali Shadi |
| 2, 3, 8 | Member 2 · Adham Aamer |
| 4, 7, 10 | Member 3 · Youssef Sherif |
| 9, 11, 12, 13 | Member 4 · Ahmed Antar |
| 15 | Everyone |

---

## 1. Title — *Ali*
Good morning. We are presenting EcoPulse, a smart home energy and solar manager written in Java. It shows the main OOP ideas through one real problem: using solar power well and keeping the important devices on in a blackout.

## 2. The problem & SDG 7 — *Adham*
Homes pay the grid for every kWh, even when the sun on the roof could power them, and a blackout turns everything off. Our project supports UN SDG 7: affordable, reliable and clean energy. The numbers come from our generated report: a 4 kW panel gives 3.40 kW at noon on a sunny day, and the bars show the real sine curve from `SolarPanel.previewPowerKw()`.

## 3. System overview — *Adham*
There are four parts: the solar panel produces, the battery stores, the grid imports and the appliances consume. Every hour, `SmartHome.simulateHour()` uses solar first, sends extra solar to the battery, uses the battery only above its 40% reserve, and takes the rest from the grid. Each hour is saved as an `HourlySnapshot`.

## 4. Class hierarchy — *Youssef*
These are our 12 model classes. `EnergyDevice` is the abstract root. `Appliance`, `SolarPanel` and `BatteryBank` extend it, and two interfaces define consuming and producing power. `SmartHome` is the controller that holds everything. *(Click a box to show its fields and methods.)*

## 5. Encapsulation — *Ali*
Every field is private, so the only way to change a value is through a method that checks it. `setRatedPowerKw()` rejects negative values, NaN and anything above 1000 kW. The red balls bounce off and only the valid value gets in. `getDateAdded()` also returns a copy, so no one can change our date from outside.

## 6. Inheritance — *Ali*
`EnergyDevice` holds the id, name, on/off state and date once, and all devices reuse them. `Appliance` adds rated power and `consumePowerKw()`. `CriticalAppliance` and `NonCriticalAppliance` only override `isCritical()`. The constructors are chained with `super(...)`.

## 7. Polymorphism — *Youssef*
`SmartHome` keeps one `ArrayList<Appliance>` and never checks which subclass each object is. When it calls `isCritical()` or `consumePowerKw()`, Java runs the right version for each object. With our `home_data.txt` the total is 1.95 kW, and a unit test checks that number.

## 8. Abstraction & interfaces — *Adham*
`EnergyDevice` and `Appliance` are abstract, so you cannot create them directly. They only say *what* every device must do, like `getCurrentPowerKw()`. `PowerConsumer` and `PowerProducer` are contracts: an appliance plugs into one and the solar panel into the other. `Weather` is a final utility class with a private constructor.

## 9. More OOP features — *Ahmed*
`Comparable` lets us sort appliances by power, which eco mode and blackout shedding use. `Cloneable` copies an appliance with its own Date object. `equals()` and `hashCode()` compare devices by id. Our two custom checked exceptions are `OverloadException` and `BatteryDepletedException`.

## 10. Blackout load shedding — *Youssef*
This is the real default home at midnight. When the grid fails, the limit is 0 kW of solar plus 3 kW from the battery, but the load is 5.55 kW. `shedExcessLoads()` sorts non-critical appliances biggest first and cuts the water heater, then the air conditioner, until the load fits. The critical devices stay on and the washing machine fits too.

## 11. File I/O & reports — *Ahmed*
`HomeFileManager.saveState()` writes the whole home to `home_data.txt` with a `PrintWriter` inside try-with-resources. `loadState()` checks the header line and every value. If the file is broken it throws `IOException` and the home is not changed. `exportSdgReport()` creates the SDG 7 report we saw on slide 2.

## 12. Testing — *Ahmed*
We have 16 JUnit 5 tests in `SmartHomeTest`, one for each important behaviour: exceptions, polymorphism, sorting, cloning, solar math, battery reserve, blackout and file loading. We use `assertThrows` for errors and `@TempDir` so the file tests never touch our real data. You run them all with `mvn clean test`.

## 13. Live demo — *Ahmed*
*(Before the defense: double-click `run-3d.bat` and keep both windows open.)* Click the button to open the EcoPulse 3D app. We will turn appliances on and off, change the weather, simulate a day, start a blackout, and save and load the home.

## 14. Team contributions — *Ali*
Each of us owned one part of the system on our own branch, and we merged everything into main. Ali built the device and appliance hierarchy, Adham the energy sources, Youssef the SmartHome engine and console app, and Ahmed the exceptions, file I/O, tests and the 3D GUI.

## 15. Thank you — *Everyone*
Thank you for listening. We are happy to answer your questions.
