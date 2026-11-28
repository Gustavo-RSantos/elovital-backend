package br.com.elovital.model.enums;

/**
 * Tipo do identificador de push enviado pelo app.
 * FID = Firebase Installation ID (firebase_messaging 17, register()).
 * FCM = token FCM clássico (getToken(), usado como reserva).
 */
public enum TipoToken {
    FID,
    FCM
}
