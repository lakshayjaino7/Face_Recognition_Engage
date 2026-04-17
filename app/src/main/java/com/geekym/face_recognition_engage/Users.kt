package com.geekym.face_recognition_engage

data class Users(
    var id: String? = null,
    var name: String? = null,//
    var email: String? = null,//
    var phone: String? = null,//
    var embeddings: String? = null,
    var status: String? = null,
    var purpose: String?= null,//
    var vehicleNumber: String?= null//
)