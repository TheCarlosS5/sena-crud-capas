FROM nginx:alpine

# Copiar los archivos estaticos del cliente web al directorio publico de Nginx
COPY . /usr/share/nginx/html

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
