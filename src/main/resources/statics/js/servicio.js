// US-10: llena las ventanas de servicios con los datos del botón tocado
document.addEventListener('DOMContentLoaded', function () {

    // Ventana para agregar o editar
    const modal = document.getElementById('servicioModal');
    if (modal) {
        modal.addEventListener('show.bs.modal', function (event) {
            const boton = event.relatedTarget;
            if (!boton) {
                return;
            }
            const header = document.getElementById('servicioModalHeader');
            document.getElementById('servicioForm').reset();
            document.getElementById('servicioId').value = '';
            document.getElementById('servicioActivo').checked = true;
            document.getElementById('servicioModalTitulo').textContent = boton.getAttribute('data-titulo') || '';
            header.classList.remove('bg-success', 'bg-warning', 'text-white');

            if (boton.getAttribute('data-modo') === 'editar') {
                document.getElementById('servicioId').value = boton.getAttribute('data-id') || '';
                document.getElementById('servicioNombre').value = boton.getAttribute('data-nombre') || '';
                document.getElementById('servicioPrecio').value = boton.getAttribute('data-precio') || '';
                document.getElementById('servicioActivo').checked = boton.getAttribute('data-activo') === 'true';
                header.classList.add('bg-warning');
            } else {
                header.classList.add('bg-success', 'text-white');
            }
        });
    }

    // Ventana para eliminar
    const eliminar = document.getElementById('eliminarServicioModal');
    if (eliminar) {
        eliminar.addEventListener('show.bs.modal', function (event) {
            const boton = event.relatedTarget;
            document.getElementById('eliminarServicioId').value = boton.getAttribute('data-id');
            document.getElementById('eliminarServicioNombre').textContent = boton.getAttribute('data-nombre');
        });
    }
});
