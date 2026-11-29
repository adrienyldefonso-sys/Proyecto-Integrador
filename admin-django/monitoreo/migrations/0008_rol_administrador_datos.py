from django.db import migrations, models


class Migration(migrations.Migration):

    dependencies = [
        ('monitoreo', '0007_administracion'),
    ]

    operations = [
        migrations.AlterField(
            model_name='usuario',
            name='rol',
            field=models.CharField(choices=[('AGRONOMO', 'Agrónomo'), ('AGRICULTOR', 'Agricultor'), ('ADMINISTRADOR_DATOS', 'Administrador de datos')], default='AGRICULTOR', max_length=20),
        ),
    ]
