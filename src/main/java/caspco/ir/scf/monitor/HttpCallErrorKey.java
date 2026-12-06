package caspco.ir.scf.monitor;

record HttpCallErrorKey(String target, int httpStatus, String errorMessage, Integer errorCode) {
}
