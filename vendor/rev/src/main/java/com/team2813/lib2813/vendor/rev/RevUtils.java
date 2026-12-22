/*
Copyright 2023-2026 Prospect Robotics SWENext Club

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
package com.team2813.lib2813.vendor.rev;

import com.revrobotics.REVLibError;
import java.util.function.Supplier;
import org.wpilib.driverstation.DriverStationErrors;

public class RevUtils {
  private static final int ATTEMPTS = 10;

  public static void revConfig(Supplier<REVLibError> configMethod) {
    REVLibError errorCode = configMethod.get();
    for (int i = 1; i <= ATTEMPTS && errorCode != REVLibError.kOk; i++) {
      DriverStationErrors.reportError(
          String.format("%s: Config Attempt %d Failed", errorCode.toString(), i), false);
      errorCode = configMethod.get();
    }
    if (errorCode != REVLibError.kOk) {
      DriverStationErrors.reportError(
          String.format("%s: Config Failed", errorCode.toString()), false);
    }
  }

  private RevUtils() {
    throw new AssertionError("Not instantiable");
  }
}
