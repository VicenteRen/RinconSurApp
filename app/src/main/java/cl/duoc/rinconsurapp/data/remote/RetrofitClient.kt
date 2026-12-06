package cl.duoc.rinconsurapp.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

     private const val URL_GATEWAY = "http://127.0.0.1:8080/"
    // private const val URL_GATEWAY = "https://vcqts9xk-8080.brs.devtunnels.ms/"

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    fun resolverUrl(ruta: String?): String? {
        if (ruta.isNullOrBlank()) return null
        if (ruta.startsWith("http://") || ruta.startsWith("https://")) return ruta
        return URL_GATEWAY.trimEnd('/') + "/" + ruta.trimStart('/')
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(URL_GATEWAY)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val observacionApi: ObservacionApi by lazy {
        retrofit.create(ObservacionApi::class.java)
    }

    val accesoApi: AccesoApi by lazy {
        retrofit.create(AccesoApi::class.java)
    }

    val usuarioApi: UsuarioApi by lazy {
        retrofit.create(UsuarioApi::class.java)
    }

    val turnoApi: TurnoApi by lazy {
        retrofit.create(TurnoApi::class.java)
    }
}