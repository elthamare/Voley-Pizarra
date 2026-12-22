'use strict';
/*
 * Service worker offline de Voley Pizarra (versión web).
 *
 * Estrategia: cache-first. En la instalación se precachean la
 * carcasa de la app y las 60 imágenes de técnica; después todo se
 * sirve desde la caché y solo se va a la red si algo no está
 * (guardando entonces la respuesta para la próxima vez).
 *
 * Ojo con el alcance: este archivo vive en web/ y su scope es
 * web/, pero las imágenes de técnica están en ../res/, fuera del
 * scope. Eso no impide cachearlas: el fetch de precacheo y las
 * peticiones de la página (que sí está en el scope) se interceptan
 * igual y la caché se consulta por URL completa.
 *
 * Para publicar cambios hay que subir la versión de la caché
 * (voley-pizarra-v2, ...): al activar se borran las cachés viejas.
 */
var CACHE_NAME = 'voley-pizarra-v1';

var CORE_ASSETS = [
  './',
  './index.html',
  './styles.css',
  './app.js',
  './logic.js',
  './icons.js',
  './technique-data.js',
  './manifest.webmanifest',
  './icon-192.png',
  './icon-512.png'
];

// Las 60 imágenes de técnica (10 acciones x 6 pasos), fuera del scope.
var TECHNIQUE_IMAGES = [
  '../res/drawable-nodpi/tecnica_bloqueo_1.jpg', '../res/drawable-nodpi/tecnica_bloqueo_2.jpg',
  '../res/drawable-nodpi/tecnica_bloqueo_3.jpg', '../res/drawable-nodpi/tecnica_bloqueo_4.jpg',
  '../res/drawable-nodpi/tecnica_bloqueo_5.jpg', '../res/drawable-nodpi/tecnica_bloqueo_6.jpg',
  '../res/drawable-nodpi/tecnica_colocacion_1.jpg', '../res/drawable-nodpi/tecnica_colocacion_2.jpg',
  '../res/drawable-nodpi/tecnica_colocacion_3.jpg', '../res/drawable-nodpi/tecnica_colocacion_4.jpg',
  '../res/drawable-nodpi/tecnica_colocacion_5.jpg', '../res/drawable-nodpi/tecnica_colocacion_6.jpg',
  '../res/drawable-nodpi/tecnica_dejada_1.jpg', '../res/drawable-nodpi/tecnica_dejada_2.jpg',
  '../res/drawable-nodpi/tecnica_dejada_3.jpg', '../res/drawable-nodpi/tecnica_dejada_4.jpg',
  '../res/drawable-nodpi/tecnica_dejada_5.jpg', '../res/drawable-nodpi/tecnica_dejada_6.jpg',
  '../res/drawable-nodpi/tecnica_plancha_1.jpg', '../res/drawable-nodpi/tecnica_plancha_2.jpg',
  '../res/drawable-nodpi/tecnica_plancha_3.jpg', '../res/drawable-nodpi/tecnica_plancha_4.jpg',
  '../res/drawable-nodpi/tecnica_plancha_5.jpg', '../res/drawable-nodpi/tecnica_plancha_6.jpg',
  '../res/drawable-nodpi/tecnica_recepcion_1.jpg', '../res/drawable-nodpi/tecnica_recepcion_2.jpg',
  '../res/drawable-nodpi/tecnica_recepcion_3.jpg', '../res/drawable-nodpi/tecnica_recepcion_4.jpg',
  '../res/drawable-nodpi/tecnica_recepcion_5.jpg', '../res/drawable-nodpi/tecnica_recepcion_6.jpg',
  '../res/drawable-nodpi/tecnica_recepcion_alta_1.jpg', '../res/drawable-nodpi/tecnica_recepcion_alta_2.jpg',
  '../res/drawable-nodpi/tecnica_recepcion_alta_3.jpg', '../res/drawable-nodpi/tecnica_recepcion_alta_4.jpg',
  '../res/drawable-nodpi/tecnica_recepcion_alta_5.jpg', '../res/drawable-nodpi/tecnica_recepcion_alta_6.jpg',
  '../res/drawable-nodpi/tecnica_remate_1.jpg', '../res/drawable-nodpi/tecnica_remate_2.jpg',
  '../res/drawable-nodpi/tecnica_remate_3.jpg', '../res/drawable-nodpi/tecnica_remate_4.jpg',
  '../res/drawable-nodpi/tecnica_remate_5.jpg', '../res/drawable-nodpi/tecnica_remate_6.jpg',
  '../res/drawable-nodpi/tecnica_saque_1.jpg', '../res/drawable-nodpi/tecnica_saque_2.jpg',
  '../res/drawable-nodpi/tecnica_saque_3.jpg', '../res/drawable-nodpi/tecnica_saque_4.jpg',
  '../res/drawable-nodpi/tecnica_saque_5.jpg', '../res/drawable-nodpi/tecnica_saque_6.jpg',
  '../res/drawable-nodpi/tecnica_saque_flotante_salto_1.jpg', '../res/drawable-nodpi/tecnica_saque_flotante_salto_2.jpg',
  '../res/drawable-nodpi/tecnica_saque_flotante_salto_3.jpg', '../res/drawable-nodpi/tecnica_saque_flotante_salto_4.jpg',
  '../res/drawable-nodpi/tecnica_saque_flotante_salto_5.jpg', '../res/drawable-nodpi/tecnica_saque_flotante_salto_6.jpg',
  '../res/drawable-nodpi/tecnica_saque_salto_1.jpg', '../res/drawable-nodpi/tecnica_saque_salto_2.jpg',
  '../res/drawable-nodpi/tecnica_saque_salto_3.jpg', '../res/drawable-nodpi/tecnica_saque_salto_4.jpg',
  '../res/drawable-nodpi/tecnica_saque_salto_5.jpg', '../res/drawable-nodpi/tecnica_saque_salto_6.jpg'
];

self.addEventListener('install', function (event) {
  event.waitUntil(
    caches.open(CACHE_NAME).then(function (cache) {
      // addAll es atómico: un solo 404 tumbaría toda la instalación.
      // Se añade recurso a recurso y se tolera el que falte (quedará
      // cacheado en su primer uso con red, ver el handler de fetch).
      var assets = CORE_ASSETS.concat(TECHNIQUE_IMAGES);
      return Promise.all(assets.map(function (url) {
        return cache.add(url).catch(function (err) {
          console.warn('[sw] no se pudo precachear', url, err);
        });
      }));
    }).then(function () {
      return self.skipWaiting();
    })
  );
});

self.addEventListener('activate', function (event) {
  event.waitUntil(
    caches.keys().then(function (names) {
      return Promise.all(names.map(function (name) {
        return name === CACHE_NAME ? null : caches.delete(name);
      }));
    }).then(function () {
      return self.clients.claim();
    })
  );
});

self.addEventListener('fetch', function (event) {
  if (event.request.method !== 'GET') return;
  event.respondWith(
    caches.match(event.request).then(function (cached) {
      if (cached) return cached;
      return fetch(event.request).then(function (response) {
        // Cachear en caliente lo que se pida con red (p. ej. una
        // imagen de técnica que no entrara en el precacheo).
        if (response && response.ok) {
          var copy = response.clone();
          caches.open(CACHE_NAME).then(function (cache) {
            cache.put(event.request, copy);
          });
        }
        return response;
      }).catch(function (err) {
        // Sin red y sin caché: en navegación, la carcasa de la app.
        if (event.request.mode === 'navigate') {
          return caches.match('./index.html');
        }
        throw err;
      });
    })
  );
});
