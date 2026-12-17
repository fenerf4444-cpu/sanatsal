extends Node3D
## Arabaları tek tek çekip kaydeden deneme sahnesi (APK'ya girmez)

func _ready() -> void:
	var env := WorldEnvironment.new()
	var e := Environment.new()
	e.background_mode = Environment.BG_SKY
	var sky := Sky.new()
	var sm := ProceduralSkyMaterial.new()
	sm.sky_top_color = Color("2a64c8")
	sm.sky_horizon_color = Color("bcd8f0")
	sm.ground_bottom_color = Color("8a6a30")
	sm.ground_horizon_color = Color("d8c080")
	sky.sky_material = sm
	e.sky = sky
	e.tonemap_mode = Environment.TONE_MAPPER_FILMIC
	env.environment = e
	add_child(env)
	var sun := DirectionalLight3D.new()
	sun.rotation = Vector3(-0.8, 0.6, 0)
	sun.shadow_enabled = true
	add_child(sun)
	var gnd := MeshUtil.part(self, MeshUtil.box(40, 0.1, 40), MeshUtil.mat(Color("c8a050")), Vector3(0, -0.05, 0))
	var cam := Camera3D.new()
	add_child(cam)
	cam.fov = 45
	var dir := "user://carshots"
	DirAccess.make_dir_recursive_absolute(dir)
	for i in 5:
		var t0 := Time.get_ticks_msec()
		var car := CarBuilder.build(i, GameData.car_color(i, 0))
		print("car ", i, " ms ", Time.get_ticks_msec() - t0)
		add_child(car)
		await get_tree().process_frame
		car.animate(0.016, 10.0, 0.2, 0.0, 1.0)
		var views := [[Vector3(4.2, 1.6, -4.2), Vector3(0, 0.7, 0)], [Vector3(-4.0, 1.2, 3.6), Vector3(0, 0.7, 0)]]
		for v in views.size():
			cam.position = views[v][0]
			cam.look_at(views[v][1])
			car.set_cockpit(false)
			for _f in 3:
				await get_tree().process_frame
			await RenderingServer.frame_post_draw
			get_viewport().get_texture().get_image().save_png("%s/car%d_%d.png" % [dir, i, v])
		# Araç içi
		cam.position = car.body.to_global(car.eye)
		cam.global_basis = car.body.global_basis * Basis.from_euler(Vector3(-0.06, 0, 0))
		cam.fov = 70
		car.set_cockpit(true)
		for _f in 3:
			await get_tree().process_frame
		await RenderingServer.frame_post_draw
		get_viewport().get_texture().get_image().save_png("%s/car%d_in.png" % [dir, i])
		cam.fov = 45
		car.queue_free()
		await get_tree().process_frame
	print("CARSHOTS OK")
	get_tree().quit()
