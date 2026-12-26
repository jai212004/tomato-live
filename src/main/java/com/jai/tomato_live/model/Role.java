package com.jai.tomato_live.model;

public enum Role {
    CUSTOMER, RESTAURANT, RIDER, ADMIN
}
//x.y.z -> x is authorisation , x contains details of the encryption algo we are using
//hs256 -> algo takes x and y and key stored in env variables and will put it in z -> x.y.z

//how is the authentication done
//x.y.z -> x and y and key , provides it to hs256 and will check the output with z ,
// if the output matches and the payload is correct -> approved else rejected