# Datos de la empresa

Manual de usuario · Punto de Venta

> **Antes de empezar:** las imágenes de este manual muestran una tienda de ejemplo, *Abarrotes La Esperanza*, con datos ficticios.

## ¿Para qué sirve?

Aquí se capturan los datos del negocio que aparecen en los **tickets**, los **comprobantes de apartado** y los **reportes de Excel**: nombre, razón social, RFC, dirección, teléfono, el mensaje de despedida del ticket y el logotipo.

Esta sección está en **Administración** y solo la usa el **gerente**.

## Cómo entrar

En el menú superior haz clic en **Administración** y elige **Empresa**.

![Datos de la empresa](img/01_pantalla_empresa.png)

1. **Nombre** comercial de la tienda (obligatorio). Es el que aparece en grande en tickets y reportes.
2. **Razón social:** nombre legal de la empresa o de la persona física.
3. **RFC** (máximo 13 caracteres).
4. **Teléfono.**
5. **Correo.**
6. **Dirección:** calle, número y colonia.
7. **Ciudad.**
8. **Estado.**
9. **CP** (código postal).
10. **Mensaje en ticket:** el texto que se imprime al final de cada ticket (máximo 200 caracteres).
11. **Logo:** la ruta del archivo de imagen (.png o .ico).
12. **Examinar:** busca el archivo del logo en la computadora.
13. **Guardar:** guarda los datos.
14. **Cancelar:** descarta los cambios.
15. **Impresora de tickets:** elige la impresora y el ancho de papel de **esta computadora** (ver abajo).

## Actualizar los datos

1. Corrige los campos que necesites.
2. Para el logo, pulsa **Examinar** y elige la imagen; se muestra una vista previa.
3. Pulsa **Guardar**.

![Datos guardados](img/02_guardado.png)

Los tickets y reportes que se generen a partir de ese momento usan los datos nuevos.

## Impresora de tickets

Cada caja puede tener una impresora distinta, así que esta configuración se guarda en la computadora (archivo `ticket.properties` en la carpeta del programa) y no en la base de datos. Hay que hacerla en cada computadora que imprima tickets.

1. **Impresora:** la impresora de tickets instalada en Windows. Con *(Preguntar al imprimir)* se abre el diálogo de impresión del sistema cada vez.
2. **Detectar:** pregunta al driver qué papel usa y muestra el ancho.
3. **Ancho del papel:**
   - **Automático:** usa el ancho que reporta el driver (si no reporta un rollo, 80 mm).
   - **58 mm:** rollo angosto; imprime unos 48 mm. Cada producto va en dos renglones.
   - **80 mm:** rollo ancho; imprime unos 72 mm. Los productos van en columnas.
   - **Personalizado:** escribe el área de impresión en milímetros.
4. **Carpeta de imágenes:** dónde se guardan los tickets con **Guardar imagen** (por defecto, *Documentos\Tickets*).
5. **Guardar una imagen de cada ticket automáticamente:** deja una copia PNG de cada ticket en esa carpeta.
6. **Imprimir prueba:** imprime una regla en milímetros dentro de un recuadro y un ticket de ejemplo.

### Ajustar el ancho con la impresión de prueba

No hace falta saber la marca ni el modelo de la impresora:

1. Deja **Automático** (o elige 58 u 80 mm si sabes el ancho del rollo) y pulsa **Imprimir prueba**.
2. Revisa el recuadro de arriba:
   - Si **se corta del lado derecho**, elige **Personalizado** y baja el ancho unos milímetros.
   - Si **sobra papel a la derecha**, súbelo.
   - La regla indica cuántos milímetros caben de verdad.
3. Repite hasta que el recuadro salga completo y pulsa **Guardar**.

Si la impresora deja mucho papel en blanco al final del ticket o no lo corta, revisa en las **Preferencias de impresión** de Windows (driver de la impresora) el tamaño de papel *rollo* y la opción de corte al final del documento.

## Mensajes que pueden aparecer

![Nombre obligatorio](img/03_nombre_obligatorio.png)

| Mensaje | Qué hacer |
|---|---|
| *El nombre de la empresa es obligatorio.* | Escribe el nombre comercial. |
| *El RFC no puede tener más de 13 caracteres.* | Revisa el RFC. |
| *El CP no puede tener más de 10 caracteres.* | Escribe solo el código postal. |
| *El mensaje no puede tener más de 200 caracteres.* | Acorta el mensaje del ticket. |
| *El archivo de logo no existe.* | Vuelve a elegir la imagen con **Examinar**. |
| *No se encontró la impresora "…".* | La impresora está apagada o desconectada, o cambió de nombre. Revísala o elige otra en **Impresora de tickets**. |

## Consejos

- Revisa estos datos antes de empezar a vender: aparecen en todo lo que entregas al cliente.
- Usa un logo sencillo y con fondo blanco para que se vea bien en el ticket. El logo debe ser .png o .jpg: un .ico no aparece en el ticket.
