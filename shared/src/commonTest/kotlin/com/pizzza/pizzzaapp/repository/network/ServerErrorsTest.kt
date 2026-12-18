package com.pizzza.pizzzaapp.repository.network

import com.pizzza.pizzzaapp.repository.network.exception.UiTayApiException
import com.pizzza.pizzzaapp.repository.network.exception.UnAuthorizedException
import com.pizzza.pizzzaapp.testing.FakeDataDataBase
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertIs

/**
 * Respuestas de error del servidor: cómo el cliente de la app (createHttpClient)
 * arma el título y el mensaje que ve el usuario, y cuándo lo trata como sesión expirada.
 */
class ServerErrorsTest {

    private val server = FakeServer()
    private val network = server.dataNetwork(FakeDataDataBase())

    /** Llama a un servicio que responde [status] con [json] y devuelve el error que lanza. */
    private suspend fun errorFor(status: Int, json: String = ""): Throwable {
        server.onStatus(HttpMethod.Get, "/pizzzeria/branch", HttpStatusCode.fromValue(status), json)
        return assertFails { network.getBranches() }
    }

    private suspend fun apiErrorFor(status: Int, json: String = ""): UiTayApiException =
        assertIs<UiTayApiException>(errorFor(status, json))

    // region Textos por defecto según el código

    @Test
    fun error_400_sin_cuerpo() = runTest {
        val error = apiErrorFor(400)

        assertEquals(400, error.code)
        assertEquals("Solicitud Incorrecta", error.title)
        assertEquals("Los datos enviados son incorrectos.", error.messageApi)
    }

    @Test
    fun error_403_sin_cuerpo_no_es_sesion_expirada() = runTest {
        val error = apiErrorFor(403)

        assertEquals("Acceso Denegado", error.title)
        assertEquals("No tienes permisos para realizar esta acción.", error.messageApi)
    }

    @Test
    fun error_404_sin_cuerpo() = runTest {
        val error = apiErrorFor(404)

        assertEquals("Recurso no Encontrado", error.title)
        assertEquals("No se encontró el recurso solicitado.", error.messageApi)
    }

    @Test
    fun error_409_sin_cuerpo() = runTest {
        val error = apiErrorFor(409)

        assertEquals("Conflicto en la Solicitud", error.title)
        assertEquals("Ocurrió un conflicto al procesar la solicitud.", error.messageApi)
    }

    @Test
    fun otro_error_4xx_usa_textos_genericos() = runTest {
        val error = apiErrorFor(422)

        assertEquals(422, error.code)
        assertEquals("Error en la Solicitud", error.title)
        assertEquals("Ocurrió un error inesperado.", error.messageApi)
    }

    @Test
    fun cuerpo_que_no_es_json_usa_los_textos_por_defecto() = runTest {
        val error = apiErrorFor(404, "<html><body>Not Found</body></html>")

        assertEquals("Recurso no Encontrado", error.title)
        assertEquals("No se encontró el recurso solicitado.", error.messageApi)
    }

    // endregion

    // region Textos que manda la API

    @Test
    fun usa_el_titulo_y_mensaje_de_la_api() = runTest {
        val error = apiErrorFor(400, """{"title":"Sin cobertura","errorMessage":"No llegamos a tu zona"}""")

        assertEquals("Sin cobertura", error.title)
        assertEquals("No llegamos a tu zona", error.messageApi)
    }

    @Test
    fun titulo_vacio_de_la_api_usa_el_titulo_por_defecto() = runTest {
        val error = apiErrorFor(400, """{"title":"","errorMessage":"Falta el teléfono"}""")

        assertEquals("Solicitud Incorrecta", error.title)
        assertEquals("Falta el teléfono", error.messageApi)
    }

    @Test
    fun mensaje_principal_con_detalles_en_lista() = runTest {
        val error = apiErrorFor(
            400, """{"errorMessage":"Datos inválidos","errorMessageDetail":["Falta el correo","Celular muy corto"]}""",
        )

        assertEquals("Datos inválidos:\n• Falta el correo\n• Celular muy corto", error.messageApi)
    }

    @Test
    fun solo_detalles_sin_mensaje_principal() = runTest {
        val error = apiErrorFor(400, """{"errorMessageDetail":["Falta el correo","Celular muy corto"]}""")

        assertEquals("• Falta el correo\n• Celular muy corto", error.messageApi)
    }

    @Test
    fun detalle_como_texto() = runTest {
        val error = apiErrorFor(400, """{"errorMessageDetail":"Falta el correo"}""")

        assertEquals("• Falta el correo", error.messageApi)
    }

    @Test
    fun detalle_como_objeto_usa_solo_los_valores_simples() = runTest {
        val error = apiErrorFor(400, """{"errorMessageDetail":{"correo":"Falta el correo","edad":18,"otro":{"x":1}}}""")

        assertEquals("• Falta el correo\n• 18", error.messageApi)
    }

    @Test
    fun los_detalles_no_repiten_el_mensaje_el_titulo_ni_duplicados() = runTest {
        val error = apiErrorFor(
            400,
            """{"title":"Revisa los datos","errorMessage":"Falta el correo",
                "errorMessageDetail":["Falta el correo","Revisa los datos","Celular muy corto","Celular muy corto"]}""",
        )

        assertEquals("Revisa los datos", error.title)
        assertEquals("Falta el correo:\n• Celular muy corto", error.messageApi)
    }

    @Test
    fun los_detalles_vacios_o_null_se_ignoran() = runTest {
        val error = apiErrorFor(400, """{"errorMessageDetail":["", null, "null", "Falta el correo"]}""")

        assertEquals("• Falta el correo", error.messageApi)
    }

    // endregion

    // region Errores del servidor (5xx)

    @Test
    fun error_500_siempre_muestra_el_mensaje_generico() = runTest {
        val error = apiErrorFor(500, """{"title":"NullPointerException","errorMessage":"stack trace..."}""")

        assertEquals(500, error.code)
        assertEquals("Ocurrió un error", error.title)
        assertEquals("Estamos sufriendo inconvenientes en los servicios, inténtelo más tarde.", error.messageApi)
    }

    @Test
    fun error_503_tambien_es_generico() = runTest {
        val error = apiErrorFor(503)

        assertEquals(503, error.code)
        assertEquals("Ocurrió un error", error.title)
    }

    // endregion

    // region Sesión expirada

    @Test
    fun error_401_es_sesion_expirada() = runTest {
        assertIs<UnAuthorizedException>(errorFor(401, """{"title":"Credenciales incorrectas"}"""))
    }

    @Test
    fun error_403_que_habla_del_token_es_sesion_expirada() = runTest {
        assertIs<UnAuthorizedException>(errorFor(403, """{"errorMessage":"Token inválido"}"""))
    }

    @Test
    fun error_403_que_dice_sesion_expirada_es_sesion_expirada() = runTest {
        assertIs<UnAuthorizedException>(errorFor(403, """{"errorMessage":"Tu sesión ha expirado"}"""))
    }

    @Test
    fun error_403_por_permisos_no_es_sesion_expirada() = runTest {
        val error = apiErrorFor(403, """{"errorMessage":"No puedes borrar pedidos de otra sucursal"}""")

        assertEquals("Acceso Denegado", error.title)
        assertEquals("No puedes borrar pedidos de otra sucursal", error.messageApi)
    }

    @Test
    fun errorCode_17_con_mensaje_de_token_es_sesion_expirada() = runTest {
        assertIs<UnAuthorizedException>(errorFor(400, """{"errorCode":17,"errorMessage":"El token venció"}"""))
    }

    @Test
    fun errorCode_17_con_otro_mensaje_no_es_sesion_expirada() = runTest {
        val error = apiErrorFor(400, """{"errorCode":17,"errorMessage":"Pedido duplicado"}""")

        assertEquals(400, error.code)
        assertEquals("Pedido duplicado", error.messageApi)
    }

    // endregion
}
