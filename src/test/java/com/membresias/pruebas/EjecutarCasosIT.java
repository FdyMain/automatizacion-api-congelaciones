package com.membresias.pruebas;

import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;

/** Punto de entrada: ejecuta con Cucumber todos los .feature de src/test/resources/features. */
@Suite
@IncludeEngines("cucumber")
@SelectPackages("features")
public class EjecutarCasosIT {}
