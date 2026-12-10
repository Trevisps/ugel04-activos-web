# Sistema de Gestión y Distribución de Activos TI - UGEL 04

Proyecto web para el registro, asignación y control patrimonial de equipos tecnológicos (laptops, PCs, tablets, proyectores, parlantes y puntos de acceso) distribuidos en las instituciones educativas de la jurisdicción de UGEL 04 (Comas, Carabayllo, Puente Piedra, Ancón y Santa Rosa).

Desarrollado bajo una arquitectura en capas con Jakarta EE 10, integrando vistas JSP/Servlets, Jakarta Faces (JSF) y servicios web RESTful sobre MySQL.

## Entorno y Tecnologías
* **Lenguaje:** Java 21
* **Plataforma:** Jakarta EE 10 (Servlets, JSP, JSTL 3.0, Jakarta Faces / Facelets, JAX-RS)
* **Servidor:** GlassFish 7.0.25
* **Base de datos:** MySQL 8.0
* **IDE:** Apache NetBeans 29
* **Frontend:** HTML5, CSS3, Bootstrap 5, JavaScript nativo

## Puesta en marcha local
1. Abrir MySQL Workbench y ejecutar el script `database.sql` para crear la base de datos `ugel04_activos_db` y sus tablas.
2. Verificar las credenciales de acceso (`usuario` y `clave`) en `ConexionDB.java`.
3. Abrir el proyecto en Apache NetBeans 29 e iniciar el servidor GlassFish 7.
4. Ejecutar **Clean and Build** y desplegar el archivo `.war`.
5. Acceder a los módulos:
   * **Módulo JSP / Servlets:** `http://localhost:8080/ugel04-activos-web/activos`
   * **Módulo Jakarta Faces (JSF):** `http://localhost:8080/ugel04-activos-web/gestion-jsf.xhtml`
   * **API REST (JSON):** `http://localhost:8080/ugel04-activos-web/api/activos`

## Estructura del Proyecto
* `ugel04.config`: Gestión de conexión JDBC mediante patrón Singleton (`ConexionDB`).
* `ugel04.modelo`: Objetos de transferencia de datos (`ActivoDTO`, `InstitucionDTO`).
* `ugel04.dao`: Interfaz e implementación de acceso a datos SQL (`IActivoDAO`, `ActivoDAO`).
* `ugel04.servicio`: Lógica de negocio, validaciones patrimoniales y cálculo de indicadores (`ActivoServicio`).
* `ugel04.controlador`: Servlet controlador para peticiones HTTP (`ActivoControlador`).
* `ugel04.jsf`: Managed Bean `@ViewScoped` para las vistas Facelets (`ActivoBean`).
* `ugel04.rest`: Configuración y endpoints RESTful en JSON (`RestConfig`, `ActivoRecursoREST`).
* `Web Pages`: Vistas JSP (`header.jsp`, `inicio.jsp`, `footer.jsp`), vistas Facelets (`gestion-jsf.xhtml`, `activo-form.xhtml`) y recursos estáticos (`css`, `imagen`, `js`).[cite: 14, 15, 16, 17, 18, 19, 20, 21, 22, 32, 33, 34, 38, 39, 40, 56, 57, 63]
