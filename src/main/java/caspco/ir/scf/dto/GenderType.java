package caspco.ir.scf.dto;

import java.util.Arrays;

public enum GenderType {

   MALE(1), FEMALE(2);


   private final int dbValue;

   GenderType(int dbValue) {
      this.dbValue = dbValue;
   }

   public int getDbValue() {
      return dbValue;
   }

   public static GenderType fromDbValue(int dbValue) {
      return Arrays.stream(values())
              .filter(type -> type.dbValue == dbValue)
              .findFirst()
              .orElseThrow(() -> new IllegalArgumentException("Invalid GenderType value: " + dbValue));
   }
}
